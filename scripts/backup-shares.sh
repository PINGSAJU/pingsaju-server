#!/bin/sh
set -eu

folder="${1:-/data/backups}"
file="$folder/shares-$(date -u +%Y%m%d-%H%M%S).db"

mkdir -p "$folder"
sqlite3 "$SHARE_DB_PATH" ".timeout 5000" ".backup '$file'"
test "$(sqlite3 "$file" 'PRAGMA integrity_check')" = ok
find "$folder" -name 'shares-*.db' -mtime +7 -delete
echo "$file"
