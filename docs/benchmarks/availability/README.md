# Availability

Checks two requirements: the system is available for at least 99% of a month, and a single outage is
not longer than 1 hour.

## Method

- UptimeRobot, a service outside of AWS, sends an HTTP request to each part of the system every 5 minutes:

| Monitor | Address | What it proves |
|---|---|---|
| Frontend | `/` | the server, HTTPS and the web app work |
| API | `/api/actuator/health` | the API and its database work |
| AI model | `/health` of the Lambda Function URL | the AI module works |

- Monitoring started on 2026-12-19.
- Planned breaks (deployments, the load test) are not excluded, they count as outages.

## Results

| Monitor | Availability in 30 days | Limit | Longest outage | Limit |
|---|---:|---:|---:|---:|
| Frontend | | ≥ 99% | | ≤ 1 h |
| API | | ≥ 99% | | ≤ 1 h |
| AI model | | ≥ 99% | | ≤ 1 h |

## Limitations

- An outage shorter than 5 minutes can be missed, and the measured length of an outage can differ from the
  real one by up to 5 minutes.
- One month does not prove the availability in the following months.
