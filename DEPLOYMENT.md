# Docker and WeChat mini-program setup

## Backend services

The Compose stack runs MySQL 8.4, Redis 7, and the Spring Boot API. It creates named persistent volumes for database data, Redis data, and local course materials/backups. MySQL initializes the checked-in `schema.sql` on first volume creation; Compose disables Flyway for this stack because the repository has no Flyway migration scripts. Database, Redis, token-signing, and browser-origin settings are provided through environment variables rather than committed credentials.

Copy `.env.example` to `.env` and replace its placeholders before starting the stack. `.env` is ignored by Git. Use a unique random `CLASSCORE_SATOKEN_JWT_SECRET` and set `CLASSCORE_CORS_ALLOWED_ORIGINS` to the exact H5 origins you serve; do not use `*`. Set `CLASSCORE_WECHAT_APP_ID` and `CLASSCORE_WECHAT_APP_SECRET` for real WeChat code exchange. `DEEPSEEK_API_KEY` is optional. The same file lists the API port, token and CAPTCHA lifetimes, upload limits, storage paths, timezone, and background cleanup/backup intervals.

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

Set `VITE_API_BASE_URL` to the reachable API base including `/core` (for example, `http://127.0.0.1:8085/core` for local browser development). Production builds fail when this value is missing, to prevent packaging a client that silently calls localhost. The H5 origin must also be listed in `CLASSCORE_CORS_ALLOWED_ORIGINS` before starting the backend. On a phone, `127.0.0.1` points to the phone itself; use a reachable HTTPS address and register it in the platform's request-domain allowlist.

For local development, copy `frontend/.env.example` to `frontend/.env.local` and adjust the API URL; that file is Git-ignored.

Build targets with `npm run build:h5`, `npm run build:mp-weixin`, or `npm run build:app`. Import `frontend/dist/build/mp-weixin` into WeChat DevTools; provide the real mini-program AppID in `frontend/src/manifest.json` and configure the HTTPS API domain. For App packaging, open the generated `frontend/dist/build/app-plus` output in HBuilderX and configure the platform signing details there. Do not put backend secrets in frontend environment variables.

The old `miniprogram/` directory is retained as a legacy native client; new feature work belongs in `frontend/`.

The admin API can enable scheduled backups with `PUT /core/admin/backup-policy` and a JSON body such as:

```json
{
  "enabled": true,
  "cron": "0 0 2 * * *",
  "retentionCount": 7
}
```

`cron` uses Spring's six-field cron syntax; retention must be 1–100 successful backups. Scheduling checks persisted settings every 30 seconds, coordinates instances with a MySQL advisory lock, and does not enqueue a backlog after downtime. The daily cleanup retains the newest configured number of successful backups, removes expired backup records and local ZIP files, preserves operation logs, and defers while a restore is running. The cleanup policy defaults to seven even before an automatic schedule is enabled. Keep the mounted data volume available and periodically verify a restore.

## WeChat mini-program

Open the `miniprogram` directory as a native mini-program project in WeChat DevTools, and replace the `touristappid` placeholder in `project.config.json` with the mini-program AppID. The development API URL is set in `miniprogram/app.js` to `http://127.0.0.1:8085/core`; change it to a reachable HTTPS API domain for device testing/release and add that domain to the WeChat request-domain allowlist. Local DevTools testing can disable URL domain checks.

The app implements account registration/login with the backend captcha, WeChat login and account binding, a heartbeat while the app is foregrounded, announcements, course browsing, and account details. The first login for a WeChat identity requires an existing account to bind it. Public registration does not grant administrator permissions; the stack does not create a privileged seed user.
