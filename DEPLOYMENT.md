# Docker and WeChat mini-program setup

## Backend services

The Compose stack runs MySQL 8.4, Redis 7, and the Spring Boot API. It creates named persistent volumes for database data, Redis data, and local course materials/backups. MySQL initializes the checked-in `schema.sql` on first volume creation; Compose disables Flyway for this stack because the repository has no Flyway migration scripts. The backend connects to MySQL as `root`; database, Redis, token-signing, and browser-origin settings are provided through environment variables rather than committed credentials. For production, create a restricted application DB user instead of using root.

Copy `.env.example` to `.env` and replace its placeholders before starting the stack. `.env` is ignored by Git. Set `CLASSCORE_DB_ROOT_PASSWORD`, `CLASSCORE_REDIS_PASSWORD`, and a unique random `CLASSCORE_SATOKEN_JWT_SECRET` (at least 32 characters). Set `CLASSCORE_WECHAT_APP_ID` and `CLASSCORE_WECHAT_APP_SECRET` for real WeChat code exchange. The backend port, CORS origins, token/CAPTCHA lifetimes, upload limits, storage paths, and cleanup/backup intervals are fixed in the project configuration. The default CORS origins are localhost H5 development origins; update `classcore.web.cors.allowed-origins` in `application.yml` if hosting H5 elsewhere.

For IDE runs, set the working directory to the repository root. The `dev` profile reads `.env` as Java properties (use unquoted values); environment variables take precedence. For standalone MySQL and Redis, the defaults are `127.0.0.1:3306/class_core` and `127.0.0.1:6379`. Initialize an empty database with `Class-Core-backend-boot/src/main/resources/db/schema.sql` first. Set the credentials above and adjust `CLASSCORE_DB_URL`, `CLASSCORE_DB_USERNAME`, `CLASSCORE_REDIS_HOST`, and `CLASSCORE_REDIS_PORT` as needed.

To use only the Compose dependencies from the IDE, run `docker compose stop backend` to free port 8085, then `docker compose up -d mysql redis`. Change the port in `CLASSCORE_DB_URL` to `3309`, set `CLASSCORE_REDIS_PORT=6381` and `SPRING_FLYWAY_ENABLED=false` in `.env`. These ports are loopback-only. The containerized backend still connects to `mysql:3306` and `redis:6379`.

Start the services from the repository root:

```sh
docker compose up --build -d
docker compose ps
docker compose logs -f backend
```

The API is published at `http://127.0.0.1:8085/core`. The schema is loaded only when the MySQL data volume is first created. Do not remove the named volumes unless you intend to delete the local database, Redis state, materials, and backups.

## Vue 3 cross-platform frontend

The primary frontend is in `frontend/` and uses Vue 3 with uni-app for H5, WeChat mini-program, and App targets. Use Node.js 22.12 or newer, then:

```sh
cd frontend
npm install
npm run dev:h5
```

Set `VITE_API_BASE_URL` to the reachable API base including `/core` (for example, `http://127.0.0.1:8085/core` for local browser development). Production builds fail when this value is missing, to prevent packaging a client that silently calls localhost. For a hosted H5 deployment, add its origin to the fixed backend CORS allowlist in `application.yml`. On a phone, `127.0.0.1` points to the phone itself; use a reachable HTTPS address and register it in the platform's request-domain allowlist.

For local development, copy `frontend/.env.example` to `frontend/.env.local` and adjust the API URL; that file is Git-ignored.

Build targets with `npm run build:h5`, `npm run build:mp-weixin`, or `npm run build:app`. Import `frontend/dist/build/mp-weixin` into WeChat DevTools; provide the real mini-program AppID in `frontend/src/manifest.json` and configure the HTTPS API domain. For App packaging, open the generated `frontend/dist/build/app-plus` output in HBuilderX and configure the platform signing details there. Do not put backend secrets in frontend environment variables.

The admin API can enable scheduled backups with `PUT /core/admin/backup-policy` and a JSON body such as:

```json
{
  "enabled": true,
  "cron": "0 0 2 * * *",
  "retentionCount": 7
}
```

`cron` uses Spring's six-field cron syntax; retention must be 1–100 successful backups. Scheduling checks persisted settings every 30 seconds, coordinates instances with a MySQL advisory lock, and does not enqueue a backlog after downtime. The hourly cleanup retains the newest configured number of successful backups, removes expired backup records and local ZIP files, preserves operation logs, and defers while a restore is running. The cleanup policy defaults to seven even before an automatic schedule is enabled. Keep the mounted data volume available and periodically verify a restore.
