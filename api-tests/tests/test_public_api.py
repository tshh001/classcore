import pytest


PUBLIC_CATALOGS = ("DEPARTMENT", "TITLE", "MAJOR", "CLASS")


def assert_success_envelope(response):
    assert response.status_code == 200, response.text
    payload = response.json()
    assert payload.get("code") == 200, payload
    return payload


@pytest.mark.api
def test_health_endpoint(live_api, api_session, api_base_url, api_timeout):
    response = api_session.get(f"{api_base_url}/health", timeout=api_timeout)

    assert_success_envelope(response)


@pytest.mark.api
def test_captcha_endpoint_returns_captcha_data(
    live_api, api_session, api_base_url, api_timeout
):
    response = api_session.get(f"{api_base_url}/user/captcha", timeout=api_timeout)
    payload = assert_success_envelope(response)

    assert payload.get("data")


@pytest.mark.api
@pytest.mark.parametrize("catalog_kind", PUBLIC_CATALOGS)
def test_public_catalog_endpoints(
    live_api, api_session, api_base_url, api_timeout, catalog_kind
):
    response = api_session.get(
        f"{api_base_url}/catalog/{catalog_kind}",
        timeout=api_timeout,
    )

    assert_success_envelope(response)
