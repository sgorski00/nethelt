import base64
import json
import socket
import threading
import time
import urllib.error
import urllib.request

import pytest

from ai_model.api import handle, serve
from factories import norm, window

API_KEY = "test-key"


def event(body=None, method="POST", path="/predict", api_key=API_KEY, base64_body=False):
    raw_body = json.dumps(body) if isinstance(body, (dict, list)) else body
    if base64_body:
        raw_body = base64.b64encode(raw_body.encode()).decode()
    return {
        "rawPath": path,
        "headers": {"X-Api-Key": api_key} if api_key else {},
        "requestContext": {"http": {"method": method}},
        "body": raw_body,
        "isBase64Encoded": base64_body,
    }


def predict_request(**overrides):
    request = {"windows": [window(m, 5.0) for m in range(3)], "norms": {"router": norm(5.0)}, "sensitivity": "MEDIUM"}
    return {**request, **overrides}


def call(artifact, **kwargs):
    result = handle(event(**kwargs), artifact, API_KEY)
    return result["statusCode"], json.loads(result["body"])


def test_predict_returns_one_result_per_window_and_model_version(artifact):
    status, body = call(artifact, body=predict_request())

    assert status == 200
    assert body["model_version"] == "test-1"
    assert len(body["results"]) == 3
    assert set(body["results"][0]) == {"device_id", "window_start", "score", "anomaly", "baseline_status", "model_version"}


def test_base64_body_is_accepted(artifact):
    status, _ = call(artifact, body=predict_request(), base64_body=True)

    assert status == 200


@pytest.mark.parametrize("api_key", [None, "wrong"])
def test_request_without_the_right_api_key_is_rejected(artifact, api_key):
    status, _ = call(artifact, body=predict_request(), api_key=api_key)

    assert status == 401


def test_empty_configured_api_key_rejects_everything(artifact):
    result = handle(event(body=predict_request(), api_key=""), artifact, "")

    assert result["statusCode"] == 401


@pytest.mark.parametrize(
    "body, message",
    [
        ("not json", "not valid JSON"),
        ([], "JSON object"),
        ({"norms": {}}, "'windows'"),
        (predict_request(norms={"router": {"median": 5.0}}), "misses"),
        (predict_request(sensitivity="EXTREME"), "sensitivity"),
        (predict_request(windows=[window(0, 5.0, device_type="PRINTER")]), "PRINTER"),
        (predict_request(windows=[{"device_id": "router"}]), "Missing window fields"),
        (predict_request(windows=[{**window(0, 5.0), "window_start": "yesterday"}]), ""),
    ],
)
def test_invalid_request_gives_bad_request(artifact, body, message):
    status, response = call(artifact, body=body)

    assert status == 400
    assert message in response["error"]


def test_health_shows_model_version_without_api_key(artifact):
    status, body = call(artifact, method="GET", path="/health", api_key=None)

    assert (status, body["model_version"]) == (200, "test-1")


def test_unknown_endpoint_is_not_found(artifact):
    status, _ = call(artifact, method="GET", path="/predict")

    assert status == 404


def test_local_server_answers_like_lambda(artifact, unused_port):
    threading.Thread(target=serve, args=(artifact, API_KEY, unused_port), daemon=True).start()
    url = f"http://127.0.0.1:{unused_port}/predict"
    request = urllib.request.Request(url, data=json.dumps(predict_request()).encode(), headers={"X-Api-Key": API_KEY})

    with wait_for_server(lambda: urllib.request.urlopen(request, timeout=5)) as answer:
        body = json.loads(answer.read())

    assert body["model_version"] == "test-1"
    assert len(body["results"]) == 3


def test_local_server_reads_chunked_body(artifact, unused_port):
    threading.Thread(target=serve, args=(artifact, API_KEY, unused_port), daemon=True).start()
    url = f"http://127.0.0.1:{unused_port}/predict"
    chunks = [chunk.encode() for chunk in json.dumps(predict_request()).partition(",")]
    request = urllib.request.Request(url, data=iter(chunks), headers={"X-Api-Key": API_KEY})

    with wait_for_server(lambda: urllib.request.urlopen(request, timeout=5)) as answer:
        body = json.loads(answer.read())

    assert len(body["results"]) == 3


@pytest.fixture
def unused_port():
    with socket.socket() as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


def wait_for_server(open_url, attempts=50):
    for _ in range(attempts):
        try:
            return open_url()
        except urllib.error.URLError:
            time.sleep(0.05)
    return open_url()
