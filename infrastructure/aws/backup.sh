#!/bin/bash
# Daily database dump to S3, run by the nethelt-backup systemd timer.
set -euo pipefail
umask 077
cd /opt/nethelt
source backup.env

file="nethelt-$(date -u +%Y-%m-%dT%H%M%SZ).dump"
trap 'rm -f "/tmp/$file"' EXIT

docker exec nh-postgres sh -c 'pg_dump -Fc -U "$POSTGRES_USER" "$POSTGRES_DB"' >"/tmp/$file"
/snap/bin/aws s3 cp "/tmp/$file" "s3://$BACKUP_BUCKET/$file" --only-show-errors
echo "Uploaded $file to $BACKUP_BUCKET"
