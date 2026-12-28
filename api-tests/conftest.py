import json
import os
from pathlib import Path

import pytest
import requests


API_BASE_URL = os.getenv("API_TEST_BASE_URL", "http://127.0.0.1:8085/core").rstrip("/")
OPENAPI_PATH = Path(__file__).resolve().parents[1] / "docs" / "api" / "openapi.json"


@pytest.fixture(scope="session")
def api_base_url():
    return API_BASE_URL


@pytest.fixture(scope="session")
def api_session():
    session = requests.Session()
    session.headers.update({"Accept": "application/json"})
    yield session
    session.close()


@pytest.fixture(scope="session")
def live_api(api_session, api_base_url, api_timeout):
    try:
        response = api_session.get(
            f"{api_base_url}/health",
            timeout=api_timeout,
        )
    except requests.RequestException as error:
        pytest.skip(f"API server is unavailable at {api_base_url}: {error}")

    assert response.status_code == 200, response.text
    assert response.json().get("code") == 200, response.text


@pytest.fixture(scope="session")
def openapi_spec():
    with OPENAPI_PATH.open(encoding="utf-8") as spec_file:
        return json.load(spec_file)


@pytest.fixture(scope="session")
def api_timeout():
    return float(os.getenv("API_TEST_TIMEOUT_SECONDS", "10"))
