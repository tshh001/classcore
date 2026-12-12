# Docker and WeChat mini-program setup

## Backend services

The Compose stack runs MySQL 8.4, Redis 7, and the Spring Boot API. It creates named persistent volumes for database data, Redis data, and local course materials/backups. MySQL initializes the checked-in `schema.sql` on first volume creation; Compose disables Flyway for this stack because the repository has no Flyway migration scripts. The checked-in `application-dev.yml` is left untouched; Compose environment overrides point the API at its containers.

Copy `.env.example` to `.env` and replace its placeholder passwords before starting the stack. `.env` is ignored by Git. Set `CLASSCORE_WECHAT_APP_ID` and `CLASSCORE_WECHAT_APP_SECRET` for real WeChat code exchange. `DEEPSEEK_API_KEY` is optional for the mini-program flows.

Start the services from the repository root:

```sh
docker compose up --build -d
docker compose ps
docker compose logs -f backend
```

The API is published at `http://127.0.0.1:8085/core`. The schema is loaded only when the MySQL data volume is first created. Do not remove the named volumes unless you intend to delete the local database, Redis state, materials, and backups.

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
