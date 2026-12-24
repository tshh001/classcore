# ClassCore API documentation

`openapi.json` is an OpenAPI 3.0.3 document covering the HTTP routes declared by the backend controllers. Import it into Apifox with **Import > OpenAPI**.

## Apifox setup

- For local development, the base URL is `http://localhost:8085/core`.
- In Apifox, replace the server URL with the deployed server address when testing a remote environment.
- Most endpoints require a logged-in user. Call `POST /auth/login`, then set the returned `tokenValue` as the `Authorization` header. Do not add a `Bearer` prefix.
- Login, registration, captcha, health, and the public department/title/major/class catalogs do not require a token.
- File uploads use `multipart/form-data`; material downloads and previews return binary content.

## Keeping the document current

The document is a checked-in snapshot of the controller routes and request DTOs. Update it whenever controller mappings or DTOs change. The application currently does not expose a runtime OpenAPI endpoint; Apifox imports this file rather than fetching a URL from the server.

Some request bodies use domain entities instead of dedicated DTOs. Those schemas are marked with the source Java type and allow additional properties; check the corresponding backend model when constructing those payloads.
