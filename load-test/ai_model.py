#!/usr/bin/env python3
"""Measures how long the AI model on AWS Lambda analyses one window of one device. Needs AWS_PROFILE."""

import getpass
import json
import re
import subprocess
import time
import urllib.request

STACK = "nethelt-ai-model"
REQUESTS = 500

BODY = {
    "sensitivity": "MEDIUM",
    "norms": {"router": {"median": 4.0, "spread": 0.5, "loss_rate": 0.005, "history_minutes": 2000}},
    "windows": [
        {"device_id": "router", "device_type": "NETWORK_DEVICE", "window_start": "2026-11-14T10:00:00",
         "n_pings": 10, "n_successful": 10, "ping_avg_1m": 4.4, "packet_loss_1m": 0.0}
    ],
}


def aws(*args):
    command = ["aws", "--region", "eu-central-1", "--output", "json", *args]
    result = subprocess.run(command, check=True, stdout=subprocess.PIPE)
    return json.loads(result.stdout)


def send_window(url, api_key):
    headers = {"X-Api-Key": api_key, "Content-Type": "application/json"}
    request = urllib.request.Request(url + "predict", json.dumps(BODY).encode(), headers)
    start = time.perf_counter()
    with urllib.request.urlopen(request) as response:
        response.read()
        return response.headers["x-amzn-RequestId"], (time.perf_counter() - start) * 1000


def show(name, times):
    times = sorted(times)
    p95 = times[int(len(times) * 0.95) - 1]
    print(f"{name}: count {len(times)}, mean {sum(times) / len(times):.1f} ms, p95 {p95:.1f} ms, max {times[-1]:.1f} ms")


url = aws("cloudformation", "describe-stacks", "--stack-name", STACK)["Stacks"][0]["Outputs"][0]["OutputValue"]
function = aws("cloudformation", "describe-stack-resource", "--stack-name", STACK,
               "--logical-resource-id", "InferenceFunction")["StackResourceDetail"]["PhysicalResourceId"]
api_key = getpass.getpass("AI_API_KEY (not shown while typing): ")

for _ in range(10):  # warm-up
    send_window(url, api_key)
calls = dict(send_window(url, api_key) for _ in range(REQUESTS))
time.sleep(30)  # the logs come with a delay

# Lambda logs the time of every request: "REPORT RequestId: ... Duration: ... Init Duration: ..."
two_weeks_ago = int(time.time() - 14 * 24 * 3600) * 1000
logs = aws("logs", "filter-log-events", "--log-group-name", f"/aws/lambda/{function}",
           "--start-time", str(two_weeks_ago), "--filter-pattern", '"REPORT RequestId"')["events"]
execution = []
cold_starts = []
for log in logs:
    request_id = re.search(r"RequestId: (\S+)", log["message"])[1]
    duration = float(re.search(r"\tDuration: (\S+)", log["message"])[1])
    init = re.search(r"Init Duration: (\S+)", log["message"])
    if init:
        cold_starts.append(float(init[1]) + duration)
    elif request_id in calls:
        execution.append(duration)

show("Execution on Lambda", execution)
show("With the network", calls.values())
show(f"Cold starts ({len(logs)} requests in 14 days)", cold_starts)
