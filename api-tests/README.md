# ClassCore API tests

This is a standalone pytest suite. It uses `requests.Session` directly; test
cases send HTTP requests without a project-specific API client wrapper.

## Install

From the repository root on Windows:

```powershell
py -m venv api-tests\.venv
api-tests\.venv\Scripts\python -m pip install -r api-tests\requirements.txt
```

## Run the OpenAPI contract checks

These checks need no running backend:

```powershell
api-tests\.venv\Scripts\python -m pytest -c api-tests\pytest.ini -m contract api-tests
```

## Run the live API tests

Start the backend with its normal local MySQL and Redis services, then run:

```powershell
$env:API_TEST_BASE_URL = "http://127.0.0.1:8085/core"
api-tests\.venv\Scripts\python -m pytest -c api-tests\pytest.ini -m api api-tests
```

The live suite checks the health and captcha endpoints, the four public
catalogs, and verifies that every protected operation documented in
`docs/api/openapi.json` rejects an unauthenticated request. Those guard checks
send no credentials and do not create or modify business records.

The login API requires a human-readable captcha. Role-specific business
workflows and write operations need real accounts and existing course/activity
IDs, so the suite deliberately does not invent test records or run destructive
operations against the configured database.

Set `API_TEST_TIMEOUT_SECONDS` to override the per-request timeout (default: 10).
