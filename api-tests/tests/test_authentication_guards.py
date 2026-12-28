import re
from urllib.parse import quote

import pytest


HTTP_METHODS = {"get", "post", "put", "patch", "delete", "head", "options"}
PUBLIC_CATALOGS = {"DEPARTMENT", "TITLE", "MAJOR", "CLASS"}
PUBLIC_PATHS = {
    "/health",
    "/auth/login",
    "/auth/wechat/login",
    "/user/captcha",
    "/user/register",
}


def protected_operations(spec):
    global_security = spec.get("security", [])
    for path, path_item in spec["paths"].items():
        if path == "/catalog/{kind}":
            continue

        for method, operation in path_item.items():
            if method.lower() not in HTTP_METHODS or path in PUBLIC_PATHS:
                continue

            security = operation.get("security", global_security)
            if security and not any(not requirement for requirement in security):
                yield method.upper(), path, operation["operationId"]


def resolve_path(path):
    return re.sub(r"\{[^}]+\}", quote("api-test-id", safe=""), path)


@pytest.mark.api
def test_all_documented_protected_operations_require_login(
    live_api, api_session, api_base_url, api_timeout, openapi_spec
):
    operations = list(protected_operations(openapi_spec))
    assert operations, "OpenAPI document did not yield protected operations"

    failures = []
    for method, path, operation_id in operations:
        response = api_session.request(
            method,
            f"{api_base_url}{resolve_path(path)}",
            timeout=api_timeout,
            allow_redirects=False,
        )
        if response.status_code != 401:
            failures.append(
                f"{method} {path} ({operation_id}): expected HTTP 401, "
                f"got {response.status_code}: {response.text[:200]}"
            )

    assert not failures, "\n".join(failures)
