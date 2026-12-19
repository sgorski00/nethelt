#!/bin/bash
# restore.sh <file>            restores into a temporary database and checks it, production is not touched
# restore.sh <file> --replace  replaces the production database
set -euo pipefail
umask 077
cd /opt/nethelt
source backup.env

file=${1:?"usage: restore.sh <file in the backup bucket> [--replace]"}
trap 'rm -f "/tmp/$file"' EXIT
/snap/bin/aws s3 cp "s3://$BACKUP_BUCKET/$file" "/tmp/$file" --only-show-errors

postgres() {
  docker exec -i nh-postgres sh -c "$1"
}

restore_into() {
  postgres "dropdb --if-exists --force -U \"\$POSTGRES_USER\" $1 && createdb -U \"\$POSTGRES_USER\" $1"
  postgres "pg_restore --exit-on-error -U \"\$POSTGRES_USER\" -d $1" <"/tmp/$file"
}

if [[ "${2:-}" == "--replace" ]]; then
  docker stop nh-web-api
  restore_into '"$POSTGRES_DB"'
  docker start nh-web-api
  echo "Production database replaced with $file"
else
  restore_into restore_test
  postgres 'psql -U "$POSTGRES_USER" -d restore_test -c "select count(*) as tables from information_schema.tables where table_schema = '\''public'\''" -c "select version, success from flyway_schema_history order by installed_rank desc limit 1"'
  postgres 'dropdb -U "$POSTGRES_USER" restore_test'
  echo "Restore of $file works"
fi
