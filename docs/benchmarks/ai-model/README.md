# AI model benchmark

Checks the requirement: the AI module processes a 1-minute window of one device in less than 100 ms.

## Method

- The model runs on AWS Lambda (arm64, 1024 MB), called through its Function URL.
- One request has one window of one device with a norm of over a day of history, so it goes through the
  Isolation Forest and not only the rules.
- 10 requests warm the function up, then 500 are sent one after another.
- **Execution** is the `Duration` that Lambda writes to CloudWatch for the request. It is compared with the
  limit, because it is the time of processing alone. The time seen by the caller also has the network.
- A cold start happens when Lambda has to start a new instance of the function. It is reported separately,
  from all requests in the logs of the last 14 days (`Init Duration`).

## Results

Run on 2026-12-29. Times in milliseconds.

| Time | Requests | Mean | p95 | Max |
|---|---:|---:|---:|---:|
| Execution | 499 | 26.5 | 34.1 | 50.6 |
| With the network | 500 | 148.9 | 162.4 | 536.1 |
| Cold start with the first request | 466 | 1840.8 | 2407.7 | 3435.5 |

The requirement is met: p95 of the execution is 34.1 ms. Cold starts were 5.4% of 8679 requests in 14 days.

## How to run

```bash
AWS_PROFILE=nethelt-admin make benchmark-ai
```

It asks for the key of the AI API and finds the address and the logs in AWS.

## Limitations

- web-api sends the windows of many devices in one request, so the time per device is shorter in practice.
- The uptime monitor calls the function every few minutes, which keeps it running and makes cold starts rarer.
