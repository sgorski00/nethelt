# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Overview

NetHelt is a network monitoring platform. It is a monorepo of four parts that talk to each other over HTTP:

- `web-api` – Spring Boot 4 / Java 25 backend (PostgreSQL, Flyway, JWT + OAuth2).
- `desktop-client` – Java agent installed inside a monitored network. It pulls monitoring tasks from `web-api`, runs them and reports back.
- `frontend` – Angular 21 web app for users.
- `ai-model` – Python (Poetry, Isolation Forest) anomaly detection on 1-minute ping windows. Every device is compared with its own norm (median and spread of its ping, its usual packet loss), one model per device type, so one model works on any network. `ai_model.inference.predict(artifact, windows, norms, sensitivity)` is a pure function; a CLI wraps it. `ai_model.api` serves it over HTTP: an AWS Lambda Function URL handler (`lambda_function.py`, SAM `template.yaml`, the `Dockerfile` trains the model during the build) and the same API as a local server (`python -m ai_model serve`, the `nh-ai-model` compose service). Deploy to AWS only by hand (`ai-model.yml` workflow). `research/` holds the data and the study that chose and tuned the model.

Maven modules are `desktop-client/*` and `web-api` (root `pom.xml`); `frontend` and `ai-model` are built separately. Java 25 is required (`java.version` in the root pom).

## Commands

Run from the repo root. `Makefile` wraps most of them.

```bash
mvn clean verify -Dspring.profiles.active=test   # all Java tests (this is what CI runs; `make test`)
mvn clean install -pl web-api -am                # build one module with its dependencies
make dist                                        # desktop client app image + archive for the current OS (`-Pdist`)
mvn test -pl web-api -Dtest=ClassName#method -Dspring.profiles.active=test   # single test
mvn verify -Pcoverage -Dspring.profiles.active=test   # JaCoCo aggregate (coverage-aggregator module only exists in this profile)
mvn spotless:apply        # format Java (google-java-format); CI runs `spotless:check` on PRs
make benchmark            # cache benchmark (Testcontainers), results in docs/benchmarks/cache
make lint                 # spotless + prettier + `ng lint --fix` for the frontend
make up / down / logs     # Docker Compose stack in infrastructure/ (needs infrastructure/.env, see .env.example)
```

Frontend (`cd frontend`): `npm install`, `ng serve`, `ng test`, `ng lint`.
AI model (`cd ai-model`): `poetry install`, `poetry run pytest`, `poetry run python -m ai_model aggregate|norms|train|predict|info ...` (see `ai-model/README.md`). Research (`cd ai-model/research`): `poetry run python main.py --export|--check SCORES|--compare|--tune`.

Java tests run with the `test` profile: `web-api` uses in-memory H2, `ddl-auto=create-drop` and Flyway disabled (`application-test.properties`), whereas production uses PostgreSQL with `ddl-auto=validate` and Flyway migrations. So a new entity needs a migration in `web-api/src/main/resources/db/migration` (`V<major>.<minor>.<patch>__name.sql`) that matches the entity, because H2 tests will not catch a mismatch.

## Architecture

### web-api

- Package-by-feature under `pl.sgorski.nethelt.webapi.features/<feature>/` with `controller`, `domain`, `dto/{command,request,response}`, `mapper` (MapStruct), `repository`, `service`. Requests map to a `command` at the controller boundary; services work with commands and domain entities.
- API versioning is header-based (`X-API-Version`, default `1.0.0`); controllers declare `@RequestMapping(value = "...", version = "1")`.
- There are two audiences with separate auth, both configured in `config/SecurityConfig.java`:
  - Users: JWT access tokens (`AccessTokenAuthenticationFilter`), plus OAuth2 login (Google/GitHub).
  - Desktop agents: `Authorization: Agent <token>` (`AgentAccessTokenAuthenticationFilter`). Everything under `/client/**` requires the `AGENT` authority, and `AgentAuthentication.getPrincipal()` carries `agentId` and `networkId`. Agent endpoints are in `*DesktopController` classes (e.g. `MonitoringTaskDesktopController`), user-facing ones in the plain `*Controller`. Every other path is `denyAll`, so a new endpoint must be added to the matchers.
- Domain: `User` → `Network` → `Agent` (one per network) and `Device` → `MonitoringTask` (type `PING`/`TELNET`/`HTTP_HEALTHCHECK`, interval, enabled flag) → type-specific `MonitoringTaskConfiguration` subclass (own table per type).
- AI analysis (`features/ai_analysis`): `AiAnalysisJob` (cron `ai.analysis.cron`, second 15 of every minute) aggregates new PING results of tasks with `aiAnalysisEnabled` into 1-minute windows (SQL in `PingWindowRepository`), computes the device norm (`DeviceNorm`, must match `device_norm` in `ai-model/src/ai_model/features.py`), sends them per sensitivity to the ai-model API (`http/client/ai_model`, configured only by `spring.http.serviceclient.ai-model.*` properties) and stores `AiAnalysisResult`s. Windows are analysed 15 s after they end (`LATE_RESULTS_GRACE`, later results are left out); new results publish `AiAnalysisResultsAddedEvent`, which evaluates `AI_ANOMALY` alert rules at once; an unavailable API only logs a warning.
- Notifications (`notification`): every `Notification` has a `NotificationType` and string `variables` (JSON column) next to a short in-app `title`/`content`. `EmailNotificationSender` rebuilds the email from them on every attempt (so retries work): `EmailTemplateRenderer` renders `templates/email/<type>.html` (inside `layout.html`, logo sent inline as `cid:logo`) and `<type>.txt` (plain-text part) with a dedicated Thymeleaf engine (`EmailTemplateConfig`). A new type needs both templates (`EmailTemplateRendererTests` renders every type); links use `notification.email.frontend-url` (`FRONTEND_URL`) and the `networkId` variable. Do not name a layout parameter like a context variable (`subject`, `content`, ...), it shadows it.
- Error logs (`features/error_log`): `ErrorLogAppenderRegistrar` attaches `DatabaseErrorLogAppender` to the Logback root logger, which puts every `ERROR` event (with the request method and path when logged during a request) into the in-memory `ErrorLogBuffer` (`error-log.buffer-size`, new entries dropped when full); `ErrorLogFlushJob` saves it every `error-log.flush-interval` inside `runWithoutCapture`, so errors logged while saving are not captured again. `ErrorLogCleanupJob` deletes entries older than `error-log.retention`. Admins browse them at `/admin/error-logs`. The `test` profile sets a long flush interval, tests call the job themselves.
- User activity (`features/user_activity`): `RefreshTokenService.generateRefreshToken` (login, registration, OAuth2 login and token refresh) records the UTC day in `user_activity_days` (`INSERT ... ON CONFLICT DO NOTHING`, one row per user and day). Admins get active and new users per day at `/admin/user-statistics` (`from`/`to` are UTC days, both included, at most 366).
- Caching (`config/cache`): Caffeine in the web-api process, cache names and TTLs in `CacheNames`. Cached: the agent task list (`MonitoringTaskClientService`, key `networkId`, cached as response DTOs), the agent principal of the auth filter (`AgentPrincipalService`, key `agentId`) and the enabled notification channels (`NotificationPreferencesService.getEnabledChannels`). Every method that changes the source data evicts with `@CacheEvict` (key `#p0`, there is no `-parameters` flag); `@EnableCaching(order)` puts the cache advice outside the transaction, so eviction runs after the commit; when the key is known only inside the method use `CacheEvictor.evictAfterCommit`. The `test` profile sets `spring.cache.type=none`. `make benchmark` (`CacheBenchmark`, not part of the build) compares none/Caffeine/Redis over HTTP and writes `docs/benchmarks/cache/results.md`; Redis is only a test dependency for it.
- Scheduling: virtual threads are on (`spring.threads.virtual.enabled`), so Spring uses `SimpleAsyncTaskScheduler`: all `fixedDelay` jobs run one after another on a single scheduler thread (`spring.task.scheduling.pool.size` has no effect), `cron` jobs get their own virtual thread. A job that can be slow (external calls) should use `cron`, like `AiAnalysisJob`.
- Scheduled jobs (`features/scheduled_job`): jobs do not use `@Scheduled`; they implement `ScheduledJob` (`schedule()` returns `JobSchedule.cron`/`fixedDelay`, property placeholders allowed, and `run()`), and `ScheduledJobSchedulingConfig` registers them. Every run, scheduled or manual, goes through `ScheduledJobService`, which keeps one run per job at a time (a scheduled tick is skipped, a manual run gets 409) and the last run in memory. The job id is the class name in kebab case without `Job` (`RefreshTokenCleanupJob` → `refresh-token-cleanup`); the frontend has labels for the ids in `models/admin/scheduled-job.ts`. Admins list them at `GET /admin/scheduled-jobs` and start one with `POST /admin/scheduled-jobs/{jobId}/run` (202, runs on `applicationTaskExecutor`).

### desktop-client

Modules: `client-core` (machine-wide PAT file shared by the CLI and the service, see `FileCredentialsStore`), `bg-client` (the monitoring service), `cli-client` (picocli commands: `auth register|status|remove` manage the stored PAT, `uninstall` runs the platform uninstaller), `gui-client` (placeholder).

Agent auth: the user registers a PAT via the CLI, `TokenProvider` exchanges it at `/client/agent/authenticate` for an agent access token, and `AuthorizationInterceptor` adds it to every request to the `web-api` HTTP service group. Without a PAT the interceptor throws `MissingCredentialsException` and the schedulers skip the tick with a warning.

Packaging: `bg-client` and `cli-client` build Spring Boot executable jars with the `exec` classifier (the plain jar stays the main artifact). The `distribution` module (only in the `dist` profile) copies them as `nethelt-agent.jar`/`nethelt.jar` and runs jpackage to build one `app-image` with a shared jlink runtime and two launchers, `nethelt` (CLI) and `nethelt-agent`, then archives it as `nethelt-core-<os>-<arch>`. jpackage puts all jars on every launcher's classpath, which is fine only because each Spring Boot fat jar keeps its classes in `BOOT-INF`. Files of a launcher are named after it, so optional components are split by name. The JDK module list is `jlink.modules` in `distribution/pom.xml`. Linux/macOS install via `distribution/src/unix/install.sh` (single file, bash 3.2 compatible because of macOS, systemd unit and launchd plist are generated inside it; `--archive-dir` installs a local build). The core archive ships a copy as `/opt/nethelt/install.sh`, which `nethelt uninstall` runs with `--uninstall`; on Windows it starts `unins000.exe` without waiting, because the running exe is locked. Windows: the `dist-windows` profile downloads WinSW (checksum `winsw.sha256`) and compiles `distribution/src/windows/nethelt.iss` with Inno Setup (`iscc`) into `nethelt-setup-<version>-windows-x64.exe`; the service id is `nethelt-agent`. Releases: `.github/workflows/desktop-client-release.yml` (tag `client-v*` publishes a GitHub release; PRs touching `desktop-client/**` and manual runs only upload artifacts), every platform job smoke-tests install/uninstall; release Web API URL from the `NETHELT_API_URL` repository variable.

bg-client runtime flow (spans several classes):
1. `TaskUpdateScheduler` polls `GET /client/monitoring-tasks` every `scheduler.update-interval-seconds`, and `HeartbeatScheduler` posts a heartbeat.
2. `MonitoringTaskService.synchronize` diffs the fetched tasks against the running ones (key = `deviceId` + task `id`, change detection via `updatedAt`) and adds, reschedules or cancels them through `ScheduledTaskManager` (`scheduleWithFixedDelay`, so `interval` is the delay between the end of one run and the start of the next).
3. On each tick the `MonitoringTaskHandler` matching the `TaskType` runs the task (`executor/handler/impl`), which uses the `NetworkOperation`s in `network/`.
4. Handlers send results through `MonitoringResultSender`. On a temporary error (no connection, 5xx, 401/408/429, missing credentials) the result goes to `ResultBuffer` (`JsonFileResultBuffer`, JSON Lines file, oldest dropped above `buffer.max-size`); other 4xx are dropped. `ResultBufferFlushScheduler` sends the oldest buffered results in one `POST /client/monitoring-results/batch` and removes them only after the API answered; if the batch is rejected (4xx) it falls back to sending them one by one. web-api treats `(task_id, executed_at)` as unique (truncated to microseconds), so resent results are skipped as duplicates and the batch never fails because of a single unknown task or invalid result. Default file location is in `ResultBufferPathProvider`; on Linux it is `/var/lib/nethelt`, the systemd `StateDirectory` of the unit (the only writable path, because of `ProtectSystem=strict`).

HTTP clients are declarative Spring `@HttpExchange` interfaces registered in `webclient/config/HttpClientConfig` (`@ImportHttpServices`, group `web-api`). Base URL is set at build time from the `nethelt.api-url` Maven property (resource filtering of `@nethelt.api-url@`, default `http://localhost:8080/api`), users cannot change it. Non-2xx responses become `WebClientException` via `WebApiResponseErrorHandler`.

## Deployment

AWS production setup is in `infrastructure/aws` (see its README): one EC2 server with its own Compose file (Caddy + frontend, web-api, PostgreSQL), deployed by the manual `deploy.yml` workflow. The server build of the frontend (`--configuration production,server`) calls the API on its own origin.

## Conventions

- Format with google-java-format via Spotless (2-space indent). Run `mvn spotless:apply` before committing; the PR check fails otherwise.
- The logo is in `branding/` (light and dark SVG), app icons are in `frontend/public` and `desktop-client/distribution/src/icons`. The frontend shows the logo through the `app-logo` component (inline SVG, follows the theme), so a logo change has to be made there too.
- Lombok is used throughout (`@RequiredArgsConstructor`, `@Getter`, `@Slf4j`); MapStruct annotation processing is configured in the root pom.
- Branches are named `net-<ticket>-<slug>`; commits are prefixed `NET-<ticket>: ...`.
- `.claude/settings.json` denies reading `.env*`, keys/keystores and `application-local.*`/`application-prod.*`, and denies `curl`/`wget`.
