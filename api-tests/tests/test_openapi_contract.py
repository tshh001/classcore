import pytest


HTTP_METHODS = {"get", "post", "put", "patch", "delete", "head", "options"}
PUBLIC_PATHS = {
    "/health",
    "/auth/login",
    "/auth/wechat/login",
    "/user/captcha",
    "/user/register",
    "/catalog/{kind}",
}


@pytest.mark.contract
def test_openapi_declares_api_paths_and_operations(openapi_spec):
    paths = openapi_spec["paths"]

    assert paths
    operations = [
        operation
        for path_item in paths.values()
        for method, operation in path_item.items()
        if method.lower() in HTTP_METHODS
    ]
    assert operations
    assert all(operation.get("operationId") for operation in operations)
    assert all(operation.get("responses") for operation in operations)


@pytest.mark.contract
def test_openapi_path_parameters_are_declared(openapi_spec):
    for path, path_item in openapi_spec["paths"].items():
        required_path_parameters = {
            part[1:-1] for part in path.split("/") if part.startswith("{") and part.endswith("}")
        }
        declared_path_parameters = {
            parameter["name"]
            for operation in path_item.values()
            if isinstance(operation, dict)
            for parameter in operation.get("parameters", [])
            if parameter.get("in") == "path"
        }
        declared_path_parameters.update(
            parameter["name"]
            for parameter in path_item.get("parameters", [])
            if parameter.get("in") == "path"
        )

        assert required_path_parameters <= declared_path_parameters, path


@pytest.mark.contract
def test_openapi_declares_authentication_scheme(openapi_spec):
    schemes = openapi_spec["components"]["securitySchemes"]

    assert schemes["SaToken"]["type"] == "apiKey"
    assert schemes["SaToken"]["in"] == "header"
    assert schemes["SaToken"]["name"] == "Authorization"


@pytest.mark.contract
def test_protected_operations_document_unauthorized_responses(openapi_spec):
    global_security = openapi_spec.get("security", [])
    protected_operations = [
        (path, method, operation)
        for path, path_item in openapi_spec["paths"].items()
        if path not in PUBLIC_PATHS
        for method, operation in path_item.items()
        if method.lower() in HTTP_METHODS
        and (security := operation.get("security", global_security))
        and not any(not requirement for requirement in security)
    ]

    assert protected_operations
    for path, method, operation in protected_operations:
        assert "401" in operation.get("responses", {}), f"{method.upper()} {path}"
