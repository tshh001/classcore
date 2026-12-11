# Authentication and mini-program integration

The existing Auth module owns account registration/login, CAPTCHA challenges, and WeChat identity linking. It uses the existing `sys_user` accounts so mini-program sessions share the same user IDs as the other backend modules.

## Configuration and database

Set WeChat credentials through the environment:

- `CLASSCORE_WECHAT_APPID` (`classcore.wechat.app-id`)
- `CLASSCORE_WECHAT_APPSECRET` (`classcore.wechat.app-secret`)
- Optional CAPTCHA lifetime: `CLASSCORE_CAPTCHA_TTLSECONDS` (seconds; default 120)

The configured MySQL schema must be initialized from the existing `db/schema.sql` before startup. Flyway then applies the Auth module migration that adds the WeChat-to-user identity mapping. Start the existing MySQL and Redis containers before starting the application.

## Flow

1. `GET /core/user/captcha` returns `captchaImg` and `captchaKey`.
2. Register through `POST /core/user/register`, or sign in with `POST /core/auth/login`. Both operations require the CAPTCHA; account login request fields are `account`, `password`, `captchaKey`, and `captchaCode`.
3. While signed in, call `POST /core/auth/wechat/bind` with the temporary `code` returned by `wx.login()`.
4. Later, call public `POST /core/auth/wechat/login` with `code`, `captchaKey`, and `captchaCode`. Only a previously linked WeChat identity can sign in.

The backend does not create an unlinked student account from an OpenID; linking an identity to an existing account preserves the application's existing `sys_user` and course-membership model.

## Profile and authorization

- `GET /core/auth/me` returns the signed-in user, currently assigned role and permission codes, and menu entries.
- `GET /core/users/me` and `PUT /core/users/me` read and update only the signed-in user's profile.
- `PUT /core/users/me/password` verifies the old password, saves a BCrypt hash, and invalidates the current session.
- `/core/admin/roles` and `/core/admin/permissions` are restricted to users with the `admin` role. Role-permission and user-role updates are validated and applied transactionally.

The existing schema does not provision an administrator account or seed an `admin` role. Provision the initial administrator through the project's trusted database setup process before using the admin APIs; public registration intentionally grants no privileged role.

## Heartbeat and offline notifications

`GET /core/heartbeat?limit=20` requires the Sa-Token session, refreshes its activity timestamp, and returns up to 100 unread rows from the existing `notification` table for that user. Notifications remain pending until the client processes them and calls `PUT /core/notifications/{notificationId}/read`; unacknowledged items are returned again, providing at-least-once delivery.

`GET /core/notifications?pageNum=1&pageSize=20&read=false` lists only the current user's notifications. `GET /core/announcements?pageNum=1&pageSize=20` returns announcements active at the current time, with pinned items first. `POST /core/feedback` stores a signed-in user's feedback as `PENDING`, and `GET /core/feedback/mine?pageNum=1&pageSize=20` returns only that user's submissions.
