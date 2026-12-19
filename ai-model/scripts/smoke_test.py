"""
Checks a running image of the inference API and measures the cold start.

lambda: the image as AWS runs it, through the Lambda Runtime Interface Emulator built into the base image
    docker run -p 9000:8080 -e API_KEY=key IMAGE
http: the same image as the local HTTP server (docker compose)
    docker run -p 8000:8000 -e API_KEY=key --entrypoint python IMAGE -m ai_model serve --model /opt/model/model.joblib
"""

import argparse
import json
import sys
import time
import urllib.error
import urllib.request

LAMBDA_INVOKE_PATH = "/2015-03-31/functions/function/invocations"
MAX_COLD_START_SECONDS = 3.0
WAIT_FOR_CONTAINER_SECONDS = 30

PREDICT_REQUEST = {
    "sensitivity": "MEDIUM",
    "norms": {"router": {"median": 4.0, "spread": 0.5, "loss_rate": 0.005, "history_minutes": 2000}},
    "windows": [
        {"device_id": "router", "device_type": "NETWORK_DEVICE", "window_start": f"2026-11-14T10:{m:02d}:00",
         "n_pings": 10, "n_successful": 10, "ping_avg_1m": 4.0 if m < 2 else 40.0, "packet_loss_1m": 0.0}
        for m in range(8)
    ],
}


def call(mode: str, base_url: str, api_key: str, method: str, path: str, body: dict | None = None) -> tuple[int, dict]:
    if mode == "lambda":
        event = {
            "rawPath": path,
            "headers": {"x-api-key": api_key},
            "requestContext": {"http": {"method": method}},
            "body": json.dumps(body) if body else None,
            "isBase64Encoded": False,
        }
        request = urllib.request.Request(base_url + LAMBDA_INVOKE_PATH, data=json.dumps(event).encode())
        with urllib.request.urlopen(request, timeout=60) as answer:
            result = json.loads(answer.read())
        return result["statusCode"], json.loads(result["body"])

    data = json.dumps(body).encode() if body else None
    request = urllib.request.Request(base_url + path, data=data, method=method, headers={"X-Api-Key": api_key})
    try:
        with urllib.request.urlopen(request, timeout=60) as answer:
            return answer.status, json.loads(answer.read())
    except urllib.error.HTTPError as error:
        return error.code, json.loads(error.read())


def wait_until_listening(base_url: str):
    deadline = time.monotonic() + WAIT_FOR_CONTAINER_SECONDS
    while True:
        try:
            urllib.request.urlopen(base_url, timeout=1)
            return
        except urllib.error.HTTPError:
            return
        except (urllib.error.URLError, ConnectionError):
            if time.monotonic() > deadline:
                raise
            time.sleep(0.2)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--mode", choices=["lambda", "http"], required=True)
    parser.add_argument("--url", required=True, help="e.g. http://localhost:9000")
    parser.add_argument("--api-key", required=True)
    args = parser.parse_args()

    wait_until_listening(args.url)
    started = time.monotonic()
    status, body = call(args.mode, args.url, args.api_key, "POST", "/predict", PREDICT_REQUEST)
    first_call = time.monotonic() - started
    started = time.monotonic()
    call(args.mode, args.url, args.api_key, "POST", "/predict", PREDICT_REQUEST)
    second_call = time.monotonic() - started

    anomalies = [result["anomaly"] for result in body.get("results", [])]
    checks = {
        "predict answers 200": status == 200,
        "one result per window": len(anomalies) == len(PREDICT_REQUEST["windows"]),
        "slow router becomes an anomaly": anomalies[-1:] == [True] and not anomalies[0],
        "wrong key is rejected": call(args.mode, args.url, "wrong", "POST", "/predict", PREDICT_REQUEST)[0] == 401,
        "health answers 200": call(args.mode, args.url, args.api_key, "GET", "/health")[0] == 200,
    }
    if args.mode == "lambda":
        checks[f"cold start under {MAX_COLD_START_SECONDS} s"] = first_call < MAX_COLD_START_SECONDS

    print(f"model {body.get('model_version')}: first call {first_call:.2f} s, next call {second_call:.3f} s")
    for name, passed in checks.items():
        print(("PASS " if passed else "FAIL ") + name)
    sys.exit(0 if all(checks.values()) else 1)


if __name__ == "__main__":
    main()
