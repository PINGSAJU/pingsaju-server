#!/usr/bin/env bash
set -euo pipefail

image="$1"
url=http://localhost:4000

cleanup() {
  docker logs pingsaju-check 2>&1 | tail -30 || true
  docker rm -f pingsaju-check >/dev/null 2>&1 || true
  docker volume rm pingsaju-check >/dev/null 2>&1 || true
}
trap cleanup EXIT

start() {
  docker run -d --name pingsaju-check -p 4000:4000 -v pingsaju-check:/data "$image" >/dev/null
  curl -fsS --retry 30 --retry-delay 1 --retry-all-errors "$url/health"
  echo
}

start
reading=$(curl -fsS "$url/v1/readings" -H 'Content-Type: application/json' \
  -d '{"birth":{"calendar":"solar","year":1990,"month":6,"day":15},"gender":"female","status":"single","question":"next_timing"}' \
  | jq -r .readingId)
share=$(curl -fsS --retry 10 --retry-delay 1 --retry-all-errors -X POST "$url/v1/readings/$reading/share" | jq -r .shareId)
docker exec pingsaju-check backup-shares

docker rm -f pingsaju-check >/dev/null
start
curl -fsS "$url/v1/shares/$share" | jq -e '.chapters | length == 4'
