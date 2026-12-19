# NetHelt on AWS

## What runs where

| Part | Where |
|------|-------|
| Frontend + HTTPS | Caddy container on one EC2 `t4g.small` (certificate from Let's Encrypt) |
| web-api, PostgreSQL | containers on the same server (`docker-compose.yml`) |
| AI model | AWS Lambda with a Function URL (`ai-model/template.yaml`) |
| Images | GitHub Container Registry, built for ARM |
| Database backups | `pg_dump` to S3 every day at 03:00 UTC, kept 14 days |

Only ports 80 and 443 are open. There is no SSH: use **EC2 → Connect → Session Manager**.
Caddy serves the app and proxies `/api` (REST and WebSocket) from one origin. Only `/api/actuator/health` of actuator is public.

## First deployment

1. **Stack** (server, fixed IP, backup bucket, GitHub deploy role), with administrator credentials:
   ```bash
   aws login --profile nethelt-admin
   AWS_PROFILE=nethelt-admin infrastructure/aws/create-stack.sh
   ```
   The GitHub OIDC provider must already exist in the account. Write down the outputs.
2. **DNS:** add an `A` record of the domain pointing to `PublicIp`.
3. **GitHub:** Settings → Environments → `production`. Under **Deployment branches and tags** allow only `main`: whoever can use this environment is root on the server.

   | Kind | Name | Value |
   |------|------|-------|
   | variable | `AWS_REGION` | `eu-central-1` |
   | variable | `AWS_DEPLOY_ROLE_ARN` | `DeployRoleArn` output |
   | variable | `AWS_INSTANCE_ID` | `InstanceId` output |
   | variable | `APP_URL` | `https://<domain>` |
   | variable | `AI_MAX_CONCURRENCY` | `0` (the account limit is 10, nothing can be reserved) |
   | secret | `AI_API_KEY` | random, at least 32 characters (`openssl rand -hex 32`) |

4. **AI model:** run the **AI model** workflow on `main` with `deploy` checked. Copy the Function URL from the log (`ApiUrl`).
5. **Secrets on the server:** open a Session Manager shell, `sudo nano /opt/nethelt/.env` and paste `server.env.example` with real values.
6. **Deploy:** run the **Deploy to AWS** workflow. The first run fails on `pull`, because new GHCR packages are private: make `nethelt-web-api` and `nethelt-web` public (GitHub → Packages → package settings), then re-run the failed job.

## After the first deployment

- **OAuth redirect URIs:** `https://<domain>/api/login/oauth2/code/google` and `.../github`.
- **Telegram:** register the webhook `https://<domain>/api/telegram/webhook` (see `../README.md`).
- **Desktop client:** set the repository variable `NETHELT_API_URL` to `https://<domain>/api` and push a `client-v*` tag.
- **Uptime monitoring** from an external service, one monitor each:
  - `https://<domain>` (frontend)
  - `https://<domain>/api/actuator/health` (web-api and database)
  - `<Function URL>/health` (AI model)

## Operations

| Task | Command (on the server, as root, in `/opt/nethelt`) |
|------|------|
| Logs | `docker compose --env-file .env --env-file release.env logs -f nh-web-api` |
| Apply a change in `.env` | `docker compose --env-file .env --env-file release.env up -d` |
| Backup now | `./backup.sh` |
| Test a restore (production untouched) | `./restore.sh <file>` |
| Restore production | `./restore.sh <file> --replace` |

Deploying again is running the **Deploy to AWS** workflow. To go back, run it on an older commit or tag.

## Cost

About 6 USD a month: public IPv4 ~3.65, 20 GB disk ~1.9, the rest cents. `t4g.small` is free for 750 hours a month until 2027-12-31 (check the [T4g page](https://aws.amazon.com/ec2/instance-types/t4/)).

The server and the backup bucket are retained when the stack is deleted. To remove them, disable termination protection on the instance first.
