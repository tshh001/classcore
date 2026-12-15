# ClassCore deployment

## Docker with a prebuilt JAR

From the repository root, run `.\start-dependencies.ps1`. It creates or preserves the Git-ignored `.env`, generates MySQL and Redis passwords when missing, and starts just those two services. You do not need to configure database/cache environment variables by hand. Keep the `.env` file: it contains the credentials for the persistent databases. The script does not reset existing volumes or replace already configured credentials. Set `CLASSCORE_SATOKEN_JWT_SECRET` and WeChat AppID/secret in `.env` when starting the backend. Put other Spring settings in `.env`; the optional containerized backend passes the file through. For a JAR running directly on the host, configure the same settings in the process environment or IDE run configuration. Compose reads `.env`; Java itself does not.

**Dependencies only:** run the script above (or `docker compose up -d --wait` after `.env` exists); MySQL and Redis start, not Java. Other backend settings—including the JWT signing secret and optional WeChat credentials—remain in `.env`. When Java runs directly on the host, configure its datasource and Redis Spring variables in the process environment to use host ports 3309 and 6381, and use the generated passwords from `.env`.

**Containerized JAR:** place exactly one executable Spring Boot JAR in `Class-Core-backend-boot/target/`. No Maven build runs inside Docker. Stop any other backend on the API port first. Run the dependency script first, then set the backend-only JWT and optional WeChat values in `.env`.

```powershell
docker compose --profile jar up -d --build --wait
docker compose --profile jar ps
Invoke-RestMethod http://127.0.0.1:8085/core/health
```

Use `docker compose --profile jar stop backend` before switching to a host JAR. Rebuild after replacing the JAR. `CLASSCORE_API_HOST_PORT` defaults to 8085 to preserve the frontend URL. The container uses the Compose services `mysql:3306` and `redis:6379`, not the standalone Java defaults. Keep `schema.sql` beside the deployment at its repository path for first startup. Flyway applies the identity migration from the JAR. Database name and root password initialize **new** volumes only. Reuse the original project name and `.env` for existing volumes; do not delete them to change settings.

## Backend services

Use JDK 17+, Maven, MySQL 8 and Redis. Start MySQL and Redis locally. For a new installation, create `class_core` with utf8mb4 and import `Class-Core-backend-boot/src/main/resources/db/schema.sql` once. Do not reimport over an existing schema. Flyway applies the WeChat identity migration on startup.

Set environment variables in the shell or IDEA's **Run → Edit Configurations → Environment variables**. The backend does not read `.env`; `.env.example` is a reference only. Restart the IDE after changing system variables. Remove stale `SPRING_DATASOURCE_*` and `SPRING_DATA_REDIS_*` overrides if they point to other services.

- Required: `CLASSCORE_DB_ROOT_PASSWORD` (password for the configured database user) and `CLASSCORE_SATOKEN_JWT_SECRET` (a unique random secret of at least 32 characters).
- MySQL defaults to `127.0.0.1:3306/class_core` as `root`. Override `CLASSCORE_DB_URL` (full JDBC URL) and `CLASSCORE_DB_USERNAME` as needed.
- Redis defaults to `127.0.0.1:6379`. Override `CLASSCORE_REDIS_HOST` and `CLASSCORE_REDIS_PORT` as needed. Set `CLASSCORE_REDIS_PASSWORD` if authentication is enabled.
- For WeChat code exchange, set `CLASSCORE_WECHAT_APP_ID` and `CLASSCORE_WECHAT_APP_SECRET`.

Run `ClassCoreApplication` in IDEA or use PowerShell from the repository root:

```powershell
mvn package
java -jar .\Class-Core-backend-boot\target\Class-Core-backend-boot-1.0-SNAPSHOT.jar
```

The API is at `http://127.0.0.1:8085/core`. Use `/core/health` to check the server and `/core/user/captcha` to exercise Redis. Keep the working directory consistent for `./data/materials` and `./data/backups`. Backup and restore require `mysqldump` and `mysql` on PATH.

## Vue 3 cross-platform frontend

The primary frontend is in `frontend/` and uses Vue 3 with uni-app for H5, WeChat mini-program, and App targets. Use Node.js 22.12 or newer, then:

```sh
cd frontend
npm install
npm run dev:h5
```

Set `VITE_API_BASE_URL` to the reachable API base including `/core` (for example, `http://127.0.0.1:8085/core` for local browser development). Production builds fail when this value is missing, to prevent packaging a client that silently calls localhost. For a hosted H5 deployment, add its origin to the fixed backend CORS allowlist in `application.yml`. On a phone, `127.0.0.1` points to the phone itself; use a reachable HTTPS address and register it in the platform's request-domain allowlist.

H5 navigation uses uni-app's configured page routes in `frontend/src/pages.json` and the History API; page changes should go through `uni.navigateTo`, `uni.switchTab`, `uni.redirectTo`, or `uni.reLaunch`, not manually assembled browser URLs. Configure the H5 web server to serve `index.html` for unknown paths (SPA history fallback), so refreshing or directly opening a route such as `/pages/profile/index` works. Mini-program and App navigation continues to use the same uni-app page APIs.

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

`cron` uses Spring's six-field cron syntax; retention must be 1–100 successful backups. Scheduling checks persisted settings every 30 seconds, coordinates instances with a MySQL advisory lock, and does not enqueue a backlog after downtime. The hourly cleanup retains the newest configured number of successful backups, removes expired backup records and local ZIP files, preserves operation logs, and defers while a restore is running. The cleanup policy defaults to seven even before an automatic schedule is enabled. Keep the data directory available and periodically verify a restore.
