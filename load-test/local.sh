#!/bin/bash
# Runs the load test once on a local copy of the server
set -e
cd "$(dirname "$0")"

trap 'docker compose down -v' EXIT
docker compose up -d --build --wait
docker compose exec -T postgres psql -q -U postgres -d load-test -v password=test -f /load-test/seed.sql

k6 run -e API_URL=http://localhost:18080/api -e PASSWORD=test test.js
