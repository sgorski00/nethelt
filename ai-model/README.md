# NetHelt - AI Model

This module looks at ping results and says whether a device works normally or something is wrong with its connection. It is meant to warn early, while the connection is getting worse, not only after the device stops answering.

## The idea in short

Every network is different. In one network 5 ms is a normal ping and 20 ms is a problem; in another one 80 ms is perfectly fine. So the model never looks at milliseconds alone. It compares every device **with its own normal behaviour** (its *norm*) and asks: *how much worse than usual is this device right now?*

How it works, step by step:

1. **One-minute windows.** Pings of a device are grouped by minute. For each minute we know how many pings were sent, how many came back, the average response time and the share of lost pings.
2. **Norm of the device.** From the device's earlier minutes we compute what is normal for it:
   - `median` - its typical average ping,
   - `spread` - how much its ping usually moves up and down,
   - `loss_rate` - how many pings it usually loses (at least 0.5%),
   - `history_minutes` - how many minutes of history the norm is based on.

   Minutes when the device was down are left out, so days when it was switched off do not make packet loss look normal.
3. **What the model sees.** For every minute two numbers are computed:
   - `deviation` - how many "usual spreads" the ping is above the device's median (0 when it is at or below normal),
   - `loss_excess` - how much more packet loss there is than usual.
4. **Isolation Forest per device type.** There is one model for `NETWORK_DEVICE`, one for `LAN_CLIENT` and one for `WIFI_CLIENT`, each trained on many different networks. It gives every minute a score from 0 (completely normal) to 1 (very unusual). WiFi devices are compared only with WiFi devices, so their naturally bigger jumps are accepted. Why these two features and why one model per type: see [research/README.md](research/README.md#features).
5. **Rules next to the model.**
   - When at least 80% of pings in a minute are lost, the device is down and the minute is an anomaly at once.
   - When the device loses many more pings than usual (e.g. 3 of 10 for a device that normally loses none), the minute is suspicious even if the ping is fine.
6. **Confirmation.** One strange minute is not enough. A minute is flagged as an anomaly only when the score stays above the threshold (or the loss is unusual) for several minutes in a row. How many minutes and which threshold depends on the device type and the chosen sensitivity.

### Sensitivity

The user chooses how sensitive the analysis is:

| Sensitivity | What it means | False alarms per device per day* | Problems warned about before the failure* |
|---|---|---|---|
| `LOW` | few alerts, almost all of them real | 0.1 | 78% |
| `MEDIUM` (default) | balance | 1.9 | 86% |
| `HIGH` | more alerts, earlier, more of them false | 4.6 | 90% |

\* Measured on networks the model had never seen. Details and how these numbers were obtained are in [research/README.md](research/README.md).

A more sensitive level always alerts at least whenever a less sensitive one does, and never later: all levels of a device type wait for the same number of minutes and differ only by the threshold.

### New devices

A device needs some history before the model can trust its norm. The model reports the status of every device:

| Status | History | What works |
|---|---|---|
| `NO_BASELINE` | less than 15 minutes | only the rules: device down, unusual packet loss |
| `LEARNING` | 15 minutes to 24 hours | the model with its own learning settings, tuned for a norm from short history, whatever sensitivity the user chose |
| `READY` | 24 hours or more | the model with the user's sensitivity |

## Project layout

```
ai-model/
├── src/ai_model/
│   ├── features.py     pings -> one-minute windows, device norm, deviation features
│   ├── model.py        the model of one device type, rules, statuses, sensitivity settings
│   ├── training.py     trains one model per device type, saves and loads the model file
│   ├── inference.py    predict(): answers for a list of windows, no files involved
│   ├── api.py          HTTP API: AWS Lambda handler and the same API as a local server
│   ├── lambda_function.py  AWS Lambda entry point, loads the model once per container
│   └── __main__.py     command line: aggregate, norms, train, predict, info, serve
├── tests/              unit tests (pytest)
├── scripts/            smoke test of the Docker image
├── Dockerfile          AWS Lambda image, trains the model during the build
├── template.yaml       AWS SAM template of the Lambda function
└── research/           data and experiments behind the chosen model (see research/README.md)
```

## Setup

You need Python 3.12 and Poetry.

```bash
cd ai-model
poetry env use 3.12
poetry install
```

`poetry install` also installs the development tools (pytest, matplotlib, openpyxl, pyyaml). The model itself needs only pandas, scikit-learn, scipy and joblib.

## Running the tests

```bash
poetry run pytest
```

The tests run in a few seconds and need no data files. They check that:

- pings are grouped into minutes correctly and an outage is recognised by the share of lost pings (so a task pinging every 30 s is not "down"),
- the norm ignores minutes when the device was down,
- the deviation and the unusual loss rule work as described above,
- the status changes from `NO_BASELINE` to `LEARNING` to `READY` with the history length,
- an alert needs several minutes in a row, and the streak does not jump between devices or over gaps,
- normal traffic is normal both in a 3 ms and in a 120 ms network,
- a device that suddenly becomes much slower than usual is flagged,
- an outage is flagged at once, even for a device without a norm,
- `LOW` never alerts more than `HIGH`,
- bad input (unknown sensitivity, unknown device type) gives a clear error.

## Trying the model yourself

All commands are run from the `ai-model` folder. Together they take a few minutes.

### 1. Create the data

```bash
cd research
poetry run python main.py --export
cd ..
```

This builds the example networks from `research/profiles.yaml` (from a stable LAN to a mobile network) out of real measurements and writes two files to `research/input/generated/`:

- `training_windows.csv` - normal traffic of all networks, for training and for computing norms,
- `labelled_windows.csv` - traffic of the same devices at other hours, with problems added on purpose. Every minute has a `label` (`normal`, `degraded`, `failure`) and `problem_kind` says what kind of problem it was (slowly growing ping, growing packet loss, a sudden jump, a short outage...).

### 2. Train the model

```bash
poetry run python -m ai_model train \
    --input research/input/generated/training_windows.csv \
    --model output/model.joblib
```

See what was trained (version, and threshold and minutes in a row for every device type and sensitivity):

```bash
poetry run python -m ai_model info --model output/model.joblib
```

### 3. Compute the norms of the devices

```bash
poetry run python -m ai_model norms \
    --history research/input/generated/training_windows.csv \
    --output output/norms.csv
```

`output/norms.csv` has one row per device: `median`, `spread`, `loss_rate`, `history_minutes`. Open it - it shows what "normal" means for each device. In the real system the web-api computes the same values from the database.

The example data has only about 5 hours per device, so every device is in the `LEARNING` status and the chosen sensitivity would make no difference. To see the full model, pretend the devices already have a full day of history:

```bash
poetry run python -c "
import pandas as pd
norms = pd.read_csv('output/norms.csv')
norms['history_minutes'] = 1440
norms.to_csv('output/norms_full_day.csv', index=False)
"
```

### 4. Run the model

```bash
poetry run python -m ai_model predict \
    --input research/input/generated/labelled_windows.csv \
    --norms output/norms_full_day.csv \
    --sensitivity MEDIUM \
    --model output/model.joblib \
    --output output/scores.csv
```

`output/scores.csv` has one row per minute:

| Column | Meaning |
|---|---|
| `score` | 0-1, how unusual the minute is (empty when the device has no norm and answered) |
| `anomaly` | the model's answer |
| `baseline_status` | `NO_BASELINE`, `LEARNING` or `READY` |
| `model_version` | which model gave the answer |

Try it also with `--sensitivity LOW` and `HIGH`, with `--norms output/norms.csv` (learning devices) and without `--norms` at all (only the rules).

### 5. Compare the answers with the labels

```bash
cd research
poetry run python main.py --check ../output/scores.csv
cd ..
```

This prints:

- a table of minutes by label and by the model's answer (e.g. how many normal minutes were flagged),
- the number of false alarms per device per day. An alarm is counted once, when it starts, however many minutes it lasts,
- for every kind of problem, the share of problems that got at least one alert.

Keep in mind that the model was trained on the same networks, only on other hours. A fair measurement, on networks the model has never seen, is done by the research study (`python main.py --tune` in `research/`).

## Using the model in code

`predict` works on plain lists and dictionaries and does not read or write files.

```python
from ai_model.inference import predict
from ai_model.training import load_artifact

artifact = load_artifact("output/model.joblib")

windows = [
    {"device_id": "router-1", "device_type": "NETWORK_DEVICE", "window_start": f"2026-11-14T10:{m:02d}:00",
     "n_pings": 10, "n_successful": 10, "ping_avg_1m": 4.0 if m < 2 else 40.0, "packet_loss_1m": 0.0}
    for m in range(8)
]
norms = {"router-1": {"median": 4.0, "spread": 0.5, "loss_rate": 0.005, "history_minutes": 2000}}

for result in predict(artifact, windows, norms, sensitivity="MEDIUM"):
    print(result["window_start"], result["score"], result["anomaly"], result["baseline_status"])
```

The router normally answers in 4 ms, then from 10:02 it needs 40 ms. The output:

```
2026-11-14T10:00:00 0.3418 False READY
2026-11-14T10:01:00 0.3418 False READY
2026-11-14T10:02:00 0.7737 False READY
2026-11-14T10:03:00 0.7737 False READY
2026-11-14T10:04:00 0.7737 False READY
2026-11-14T10:05:00 0.7737 True READY
2026-11-14T10:06:00 0.7737 True READY
2026-11-14T10:07:00 0.7737 True READY
```

The slow minutes get a high score at once, but the anomaly is reported only in the fourth slow minute, because a network device needs 4 minutes in a row. Exact scores depend on the trained model.

Things to remember when calling `predict`:

- send a few previous minutes of each device together with the new ones, because an anomaly needs several minutes in a row,
- every device needs its norm in `norms`; a device without one is checked only by the rules,
- `predict` raises `ValueError` for a missing window field, an unknown device type or an unknown sensitivity.

## HTTP API

The model is served as an HTTP API: on AWS Lambda behind a Function URL, and locally as a plain HTTP server with exactly the same requests and answers. Every request except `GET /health` needs the `X-Api-Key` header.

`POST /predict`

```json
{
  "sensitivity": "MEDIUM",
  "norms": {"router-1": {"median": 4.0, "spread": 0.5, "loss_rate": 0.005, "history_minutes": 2000}},
  "windows": [
    {"device_id": "router-1", "device_type": "NETWORK_DEVICE", "window_start": "2026-11-14T10:05:00",
     "n_pings": 10, "n_successful": 10, "ping_avg_1m": 40.0, "packet_loss_1m": 0.0}
  ]
}
```

The answer has `model_version` and `results`, one per window in the order of the request, with the same fields as `predict` returns. `sensitivity` is optional (`MEDIUM`), so is `norms` (devices without a norm are checked only by the rules).

| Answer | When |
|---|---|
| 200 | results |
| 400 | invalid request, `error` says what is wrong (missing window field, norm without `spread`, unknown device type or sensitivity...) |
| 401 | missing or wrong `X-Api-Key` |
| 404 | unknown path |

`GET /health` answers `{"status": "UP", "model_version": "..."}` without a key, so uptime monitors can call it.

### Running it locally

With Docker Compose (needs `AI_API_KEY` in `infrastructure/.env`), the API is at `http://localhost:8000`:

```bash
make up
```

Without Docker, with a model trained as above:

```bash
API_KEY=dev-key poetry run python -m ai_model serve --model output/model.joblib --port 8000
```

## Deploying a model

A trained model is one file (`model.joblib`). It contains the version, the training date and one model per device type with the thresholds for every sensitivity and for the learning phase. joblib stores Python objects, so the file must be loaded with the same versions of this package and of scikit-learn that trained it. Every answer carries `model_version`, so you can always tell which model produced it.

The `Dockerfile` builds an AWS Lambda image and trains the model inside the build, from the research data, with the library versions from `poetry.lock`. The image therefore always contains a model that matches its code. The same image runs the local HTTP server in Docker Compose.

Check the image as AWS would run it (the base image contains the Lambda Runtime Interface Emulator):

```bash
docker build -t ai-model-lambda .
docker run -d -p 9000:8080 -e API_KEY=key ai-model-lambda
python3 scripts/smoke_test.py --mode lambda --url http://localhost:9000 --api-key key
```

The smoke test sends a few requests, checks the answers and measures the cold start (about 1.2 s locally). The GitHub workflow `ai-model.yml` runs the tests and both smoke tests on every pull request that touches `ai-model/`.

### AWS

`template.yaml` (AWS SAM) creates the Lambda function (arm64, 1 GB of memory), its Function URL and a log group kept for 14 days. The key is checked by the function, so web-api needs no AWS credentials. Reserved concurrency (`MaxConcurrency`, 2 by default) caps the cost; a new AWS account has a concurrency limit of 10 and cannot reserve any, so it needs `MaxConcurrency=0`.

Deployment runs only by hand: the `AI model` workflow with `deploy` checked. It needs in GitHub:

| Name | Kind | Value |
|---|---|---|
| `AWS_DEPLOY_ROLE_ARN` | variable | IAM role that GitHub Actions can assume through OIDC, allowed to deploy CloudFormation, Lambda and ECR |
| `AWS_REGION` | variable | e.g. `eu-central-1` |
| `AI_API_KEY` | secret | at least 32 characters, the same value web-api uses |
| `AI_MAX_CONCURRENCY` | variable, optional | see above |

The stack prints `ApiUrl`, the base URL for web-api. With the expected traffic the function fits in the Lambda free tier (1 million requests and 400,000 GB-seconds a month); the image in ECR (about 300 MB compressed) is free for the first 12 months, then costs about $0.03 a month.

## Known limitations

- All example networks are built from one real measurement of about 10 hours with 7 devices, only one of them on WiFi. Real data from more networks and longer periods would make the numbers more reliable.
- The model was checked only with a ping every 6 seconds (10 pings per minute). With rarer pings the minute average is noisier, and it was not tested yet.
- The 24 hours of the learning phase is an assumption; the available data covers only about 5 hours per device.
- The norm mixes day and night. A device that is slower during working hours may get more false alarms in the morning.
