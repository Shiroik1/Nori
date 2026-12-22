#!/bin/sh
# Run on the database host or on a configured client with the MySQL tools installed.
set -eu
# Restrict access to backups containing account and student data.
umask 077
: "${NORI_DB_PASSWORD:?Set NORI_DB_PASSWORD in this shell}"
dir=$(cd "$(dirname "$0")/.." && pwd)/backups
mkdir -p "$dir"
file="$dir/nori-$(date -u +%Y%m%dT%H%M%SZ).sql"
tmp=$(mktemp "$dir/.snapshot.XXXXXX")
trap 'rm -f "$tmp"' EXIT
# Export a consistent snapshot to a temporary file before publishing it.
MYSQL_PWD="$NORI_DB_PASSWORD" mysqldump --no-defaults --protocol=TCP \
    --host="${NORI_DB_HOST:-localhost}" --port="${NORI_DB_PORT:-3306}" --user="${NORI_DB_USER:-nori_app}" \
    --ignore-table=nori.monitoring_scope --ignore-table=nori.study_events \
    --single-transaction --quick --no-tablespaces --set-gtid-purged=OFF \
    --default-character-set=utf8mb4 --skip-add-drop-table --skip-add-locks nori > "$tmp"
test -s "$tmp"
# The app account can read these views but lacks SHOW VIEW. Use the project definitions.
views="$(dirname "$0")/15_teacher_monitoring.sql"
test "$(grep -c '^CREATE OR REPLACE SQL SECURITY INVOKER VIEW ' "$views")" = 2
printf '\nSET NAMES utf8mb4;\n' >> "$tmp"
sed -n '/^CREATE OR REPLACE SQL SECURITY INVOKER VIEW /,/;$/p' "$views" >> "$tmp"
# Publish the completed backup without overwriting an existing snapshot.
ln "$tmp" "$file"
printf 'Saved %s\n' "$file"
