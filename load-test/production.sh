#!/bin/bash
# Runs the load test 3 times on the AWS server. Needs AWS_PROFILE.
# "production.sh cleanup" only removes the test data.
set -e
cd "$(dirname "$0")"

export AWS_REGION=eu-central-1
RESULTS=../docs/benchmarks/load/results.txt
PSQL='docker exec -i nh-postgres sh -c '\''psql -q -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
SERVER=$(aws cloudformation describe-stacks --stack-name nethelt \
  --query "Stacks[0].Outputs[?OutputKey=='InstanceId'].OutputValue" --output text)

run_on_server() {
  id=$(aws ssm send-command --instance-ids "$SERVER" --document-name AWS-RunShellScript \
    --parameters "$(jq -n --arg command "$1" '{commands: [$command]}')" --query Command.CommandId --output text)
  status=InProgress
  while [ "$status" = InProgress ] || [ "$status" = Pending ]; do
    sleep 5
    status=$(aws ssm get-command-invocation --command-id "$id" --instance-id "$SERVER" --query Status --output text)
  done
  aws ssm get-command-invocation --command-id "$id" --instance-id "$SERVER" \
    --query '[Status,StandardOutputContent,StandardErrorContent]' --output text
  [ "$status" = Success ]
}

cleanup() {
  echo "Removing test data"
  run_on_server "echo $(base64 -w0 cleanup.sql) | base64 -d | $PSQL'"
}

if [ "$1" = cleanup ]; then
  cleanup
  exit
fi

echo "Database backup"
run_on_server /opt/nethelt/backup.sh

echo "Adding test data"
password=$(openssl rand -hex 16)
trap cleanup EXIT
run_on_server "echo $(base64 -w0 seed.sql) | base64 -d | $PSQL -v password=$password'"

rm -f "$RESULTS"
for run in 1 2 3; do
  echo "Run $run of 3, about 12 minutes"
  k6 run --quiet -e API_URL=https://nethelt.app/api -e PASSWORD="$password" test.js | tee -a "$RESULTS"
done
