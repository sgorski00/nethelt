# Load test

Checks two requirements: the system handles at least 100 concurrent users, and the API answers 95%
of requests in less than 500 ms. The tool is [k6](https://grafana.com/docs/k6/) (open source).

## Method

- A concurrent user is a person who is logged in, opens a page of the console and stays on it for
  1-5 seconds (random) before opening the next one. 100 of them work at the same time.
- Every user has an own account. A user logs in, opens 20 pages and logs in again.
- A page sends the same requests as the frontend does, in parallel:

| Page | Share | Requests |
|---|---:|---|
| Metrics | 40% | metrics of the last 24 h, device list, active alerts |
| Devices | 25% | page of devices, active alerts |
| Results | 25% | device list, tasks of a random device, its newest 20 results |
| Alerts | 10% | device list, page of alerts |

- Test data: 100 accounts, each with one network, 10 devices, one PING task per device every 60 s and
  26 hours of results (1 560 000 results in total).
- Users join during the first minute. The first 2 minutes are a warm-up (JIT, connection pools,
  caches) and are not measured. The next 10 minutes are measured. The test runs 3 times.
- The requirement is met when every run has p95 below 500 ms and less than 1% failed requests.

## Results before the optimisation

Run on 2026-12-29 on the AWS server (`t4g.small`, 2 vCPU, 2 GB). Times in milliseconds.

| Run | Requests | Failed | Mean | p95 | Requirement |
|---|---:|---:|---:|---:|---|
| 1 | 46828 | 0% | 232 | 869 | not met |
| 2 | 48806 | 0% | 175 | 710 | not met |
| 3 | 48602 | 0% | 165 | 673 | not met |

p95 of the main endpoints:

| Endpoint | Run 1 | Run 2 | Run 3 |
|---|---:|---:|---:|
| Login | 605 | 537 | 484 |
| Devices | 489 | 327 | 308 |
| Results | 546 | 387 | 356 |
| Metrics | 1280 | 1046 | 1034 |
| Alerts | 476 | 316 | 343 |

All endpoints are in `results-before.csv`. The slowest one is metrics: 14% of the requests, but over 40% of
the total response time. The highest CPU usage of the server was 93%.

## Optimisation

1. The metrics page runs three queries over the results of the last 24 h (about 14 000 rows). The index only
   told where the rows are, so the database read each of them from the table. The index now also has the
   `success` and `response_time_ms` columns, and the queries use `COUNT(*)` instead of `COUNT(r)`, so they
   need only the index.
2. The first test after this change was worse: p95 was 1.93 s and it was stopped after one run. The index
   grew from 60 to 127 MB, so the table and the index no longer fit in the memory of the database, and the
   disk reached its limit of 3000 reads per second. Most of the reads came from the query that counts all
   results of a task for the results page, because it still read the table. It now uses `COUNT(*)` too.

## Results after the optimisation

Run on 2026-12-29 on the same server, with the same scenario and data. Times in milliseconds.

| Run | Requests | Failed | Mean | p95 | Requirement |
|---|---:|---:|---:|---:|---|
| 1 | 51732 | 0% | 80 | 212 | met |
| 2 | 51864 | 0% | 76 | 197 | met |
| 3 | 51951 | 0% | 75 | 195 | met |

p95 of the main endpoints:

| Endpoint | Run 1 | Run 2 | Run 3 |
|---|---:|---:|---:|
| Login | 306 | 269 | 298 |
| Devices | 101 | 90 | 89 |
| Results | 151 | 140 | 142 |
| Metrics | 416 | 378 | 386 |
| Alerts | 103 | 92 | 90 |

The output of k6 is in `results.txt`. The highest CPU usage of the server fell from 93% to 65%.
Both requirements are met.

## How to run

```bash
make load-test                                          # once, on a local copy of the server
AWS_PROFILE=nethelt-admin make load-test-production     # 3 times, on AWS, about 45 minutes
```

The production test makes a database backup, adds the test data and removes it at the end. The summary
printed by k6 is saved in `results.txt`.

## Limitations

- Only the traffic of users is simulated. Agents sending results and the AI analysis are not part of it.
- All users connect from one computer, so the time includes the network between it and the server.
- All tasks are of the PING type and the accounts have no alerts.
- The local trial limits memory like the server and uses two CPU cores, but the cores of a laptop are
  faster than those of `t4g.small`, and there is no Caddy or HTTPS in front of the API.
