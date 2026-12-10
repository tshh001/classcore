# Backend mini-program APIs

The backend exposes a platform-neutral REST API and currently implements WeChat mini-program authorization-code login. A first successful login creates the local account. The same REST/session contract can be extended with another identity-provider adapter without changing notice or session APIs.

## Configuration and database

The existing application profiles and database/Redis values are unchanged. Supply WeChat credentials through environment variables rather than source-controlled configuration:

- `CLASSCORE_WECHAT_APPID` (binds to `classcore.wechat.app-id`)
- `CLASSCORE_WECHAT_APPSECRET` (binds to `classcore.wechat.app-secret`)
- Optional captcha challenge lifetime: `CLASSCORE_CAPTCHA_TTLSECONDS` (default: 120)

Flyway applies the versioned schema migration at startup. The configured MySQL account must be able to create the account and notice tables. Start the already-configured MySQL and Redis containers before starting the application.

## API contract

All paths below are relative to the existing `/core` context path. Successful and business-error responses use the existing `Result` envelope.

| Method and path | Authentication | Purpose |
| --- | --- | --- |
| `POST /api/auth/captcha` | Public | Returns `captchaId`, a PNG data URI in `imageData`, and `expiresInSeconds`. |
| `POST /api/auth/wechat/login` | Public | Exchanges the mini-program `wx.login()` code and captcha fields for a Sa-Token session. |
| `POST /api/auth/logout` | Required | Logs out the current session. |
| `GET /api/heartbeat?limit=20` | Required | Refreshes Sa-Token activity and returns pending system/course notices (1–100 per request). |
| `POST /api/notices/acknowledge` | Required | Acknowledges notices after the client has processed them. |

Login request:

```json
{
  "code": "temporary-code-from-wx.login",
  "captchaId": "id-from-captcha-response",
  "captchaCode": "answer-from-image"
}
```

Acknowledgment request:

```json
{
  "noticeIds": [123, 124]
}
```

Notices remain pending until acknowledged, so polling is at-least-once: clients should process by notice ID and acknowledge only after successful handling. `NoticeService.publishToStudent(...)` is the backend integration point for existing or future business code to create a student's system/course notice; there is deliberately no unauthenticated notice-publishing endpoint.

The heartbeat only refreshes Sa-Token activity and returns pending notices. It does not extend the configured absolute token lifetime or maintain a separate online-presence record.
