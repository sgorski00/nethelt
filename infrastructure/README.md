# NetHelt Infrastructure

Docker Compose configuration for the NetHelt project.

## Services

| Service | Port | Description |
|---------|------|-------------|
| `nh-postgres` | 5432 | PostgreSQL database |
| `nh-web-api` | 8080 | Spring Boot REST API |
| `nh-frontend` | 80 | Angular web application |
| `nh-ai-model` | 8000 | AI anomaly detection API (AWS Lambda) |

## Environment Setup

1. Create a local environment file:
```bash
cp .env.example .env
```

2. Edit `.env` and provide required values:
```bash
nano .env
```

### Environment Variables

#### Database

| Variable | Description | Default |
|----------|-------------|---------|
| `POSTGRES_USER` | Database user | `postgres` |
| `POSTGRES_PASSWORD` | Database password | `postgres` |
| `POSTGRES_DB` | Database name | `nh-db` |

#### Security

| Variable | Description |
|----------|-------------|
| `JWT_SECRET_KEY` | Secret key used for signing JWT tokens |
| `JWT_EXPIRATION` | Access token expiration time |
| `REFRESH_TOKEN_EXPIRATION` | Refresh token expiration time |
| `LOGIN_MAX_FAILED_ATTEMPTS` | Failed logins allowed for one email from one client address before the API answers 429 (default `5`) |
| `LOGIN_ATTEMPTS_WINDOW` | Time after the first failed login when the counter starts again (default `15m`) |
| `ADMIN_EMAIL` | Email of the first admin, created on startup while there is no active admin (an existing account with this email gets the admin role) |
| `ADMIN_PASSWORD` | Password of the first admin: 8+ chars, uppercase, lowercase, digit and special char. Used only when the account is created |

#### OAuth2

| Variable | Description |
|----------|-------------|
| `GOOGLE_CLIENT_ID` | Google OAuth2 client ID |
| `GOOGLE_CLIENT_SECRET` | Google OAuth2 client secret |
| `GITHUB_CLIENT_ID` | GitHub OAuth2 client ID |
| `GITHUB_CLIENT_SECRET` | GitHub OAuth2 client secret |

#### Frontend

| Variable | Description |
|----------|-------------|
| `FRONTEND_URL` | Frontend application URL |
| `FRONTEND_OAUTH2_SUCCESS_URL` | OAuth2 success redirect URL |
| `FRONTEND_OAUTH2_FAILURE_URL` | OAuth2 failure redirect URL |
| `ALLOWED_CORS_ORIGINS` | Allowed frontend origins |

#### AI model

| Variable | Description |
|----------|-------------|
| `AI_API_KEY` | Key of the AI anomaly detection API, sent by web-api in the `X-Api-Key` header |

web-api reaches the model at `AI_API_URL`, set to `http://nh-ai-model:8000` by the compose file (outside Docker the default is `http://localhost:8000`).

#### Error logs

| Variable | Description | Default |
|----------|-------------|---------|
| `ERROR_LOG_RETENTION` | How long saved web-api error logs are kept, older ones are deleted every night | `30d` |

#### Mail

| Variable | Description |
|----------|-------------|
| `SPRING_MAIL_HOST` | SMTP server host |
| `SPRING_MAIL_PORT` | SMTP server port |
| `SPRING_MAIL_USERNAME` | SMTP username |
| `SPRING_MAIL_PASSWORD` | SMTP password |
| `MAIL_FROM` | Sender address, needed when the user name is not an email address |

#### Telegram

| Variable | Description |
|----------|-------------|
| `TELEGRAM_BOT_TOKEN` | Bot token from [@BotFather](https://t.me/BotFather) (`/newbot`) |
| `TELEGRAM_BOT_USERNAME` | Bot username without `@`, used in the link that connects a user account |
| `TELEGRAM_WEBHOOK_SECRET` | Random secret, Telegram sends it in the `X-Telegram-Bot-Api-Secret-Token` header (e.g. `openssl rand -hex 32`) |

Without `TELEGRAM_BOT_USERNAME` the channel is skipped and nothing is sent.

Register the webhook once, after web-api is reachable from the internet over HTTPS (locally use a tunnel, e.g. `ngrok http 8080`). Run it again if the URL changes:

```bash
curl "https://api.telegram.org/bot<TELEGRAM_BOT_TOKEN>/setWebhook" \
  -d "url=https://<your-host>/api/telegram/webhook" \
  -d "secret_token=<TELEGRAM_WEBHOOK_SECRET>"
```

Check it with `getWebhookInfo`. Then a user connects Telegram in notification preferences: **Connect**, open the bot link, press **Start**.

## Running

From the project root directory:

```bash
# Start all services
make up

# Stop all services
make down

# View logs
make logs

# Rebuild images
make build
```

Or using docker-compose directly:

Run services:
```bash
docker-compose -f infrastructure/docker-compose.yml up -d
```

Stop services:
```bash
docker-compose -f infrastructure/docker-compose.yml down
```

## Access

After starting the stack:

| Service | URL |
|---------|-----|
| Frontend | http://localhost |
| Web API | http://localhost:8080 |
| AI model API | http://localhost:8000 |

## Volumes

- `nh-postgres-data` - PostgreSQL data persistence

## Network

All services communicate through the Docker bridge network: `nh-network`

Internal service communication uses container names:

```
nh-postgres:5432
nh-web-api:8080
nh-ai-model:8000
```