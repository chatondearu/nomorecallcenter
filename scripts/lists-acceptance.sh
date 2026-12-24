#!/usr/bin/env bash
# Lists acceptance: compose → migrate → auth member → ARCEP seed → authenticated sync
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

API_PORT="${API_PORT:-3000}"
POSTGRES_PORT="${POSTGRES_PORT:-5432}"
DATABASE_URL="${DATABASE_URL:-postgresql://nmcc:nmcc@localhost:${POSTGRES_PORT}/nmcc}"
BASE_URL="http://127.0.0.1:${API_PORT}"
export NUMBER_HASH_SECRET="${NUMBER_HASH_SECRET:-acceptance-number-hash-secret}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

ADMIN_EMAIL="${AUTH_ACCEPT_ADMIN_EMAIL:-admin@example.com}"
ADMIN_PASSWORD="${AUTH_ACCEPT_ADMIN_PASSWORD:-AdminPass123!}"

echo "[lists] wiping compose volumes for a clean instance"
docker compose down -v >/dev/null 2>&1 || true

echo "[lists] docker compose up -d --build"
docker compose up -d --build

echo "[lists] waiting for API health"
for i in $(seq 1 60); do
  if curl -fsS "${BASE_URL}/api/health" | grep -q '"ok":true'; then
    echo "[lists] health OK"
    break
  fi
  if [[ "$i" -eq 60 ]]; then
    echo "[lists] health check failed"
    docker compose logs api postgres || true
    exit 1
  fi
  sleep 2
done

echo "[lists] drizzle migrate"
DATABASE_URL="$DATABASE_URL" pnpm --filter @nmcc/db drizzle:migrate

echo "[lists] rows from before named lists are migrated into them (scratch database)"
# $1 database, rest psql arguments
psql_in() { local name="$1"; shift; docker compose exec -T postgres psql -v ON_ERROR_STOP=1 -q -U nmcc -d "$name" "$@"; }
psql_in nmcc -c 'create database premigration'
for file in modules/db/drizzle/migrations/000[0-7]_*.sql; do
  psql_in premigration <"$file" >/dev/null
done
psql_in premigration -c "insert into list_entries (pattern, source, attribution, source_date, revision) values
  ('089299', 'arcep-majnum', 'x', '2026-01-01', 1), ('019988', 'proposal', 'x', '2026-01-02', 1)"
cat modules/db/drizzle/migrations/0008_*.sql | psql_in premigration -1 >/dev/null
MIGRATED="$(psql_in premigration -tAc "select string_agg(pattern || '=' || list_slug, ',' order by pattern) from list_entries")"
[[ "$MIGRATED" == "019988=proposals,089299=fr-premium-0892" ]] || { echo "[lists] bad migration: ${MIGRATED}"; exit 1; }

echo "[lists] register bootstrap admin (member session)"
curl -fsS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -H 'content-type: application/json' \
  -X POST "${BASE_URL}/api/auth/sign-up/email" \
  -d "{\"name\":\"Admin\",\"email\":\"${ADMIN_EMAIL}\",\"password\":\"${ADMIN_PASSWORD}\"}" \
  | grep -q "$ADMIN_EMAIL"

echo "[lists] reject unauthenticated sync"
HTTP_UNAUTH="$(curl -sS -o /tmp/nmcc-lists-unauth.json -w '%{http_code}' \
  "${BASE_URL}/api/lists/sync" || true)"
if [[ "$HTTP_UNAUTH" != "401" ]]; then
  echo "[lists] expected 401 for unauthenticated sync, got HTTP ${HTTP_UNAUTH}"
  cat /tmp/nmcc-lists-unauth.json || true
  exit 1
fi
echo "[lists] unauthenticated sync rejected (HTTP 401)"

echo "[lists] seed the ARCEP lists twice: same active set, a stale MAJNUM tranche is tombstoned"
psql_in nmcc -c "insert into list_entries (list_slug, pattern, source, attribution, source_date, revision)
  values ('fr-premium-0892', '089299', 'arcep-majnum', 'x', '2026-01-01', 0)"
active_set() { psql_in nmcc -tAc "select string_agg(list_slug || ':' || pattern, ',' order by list_slug, pattern) from list_entries where active"; }
DATABASE_URL="$DATABASE_URL" pnpm --filter @nmcc/db lists:seed
FIRST_SET="$(active_set)"
DATABASE_URL="$DATABASE_URL" pnpm --filter @nmcc/db lists:seed
[[ "$(active_set)" == "$FIRST_SET" ]] || { echo "[lists] a second seed changed the active set"; exit 1; }
[[ "$(psql_in nmcc -tAc "select active from list_entries where pattern = '089299'")" == "f" ]] || { echo "[lists] stale tranche still active"; exit 1; }
[[ "$(psql_in nmcc -tAc "select string_agg(slug, ',' order by slug) from lists where enabled")" == "fr-npv,fr-premium-0892,proposals" ]] \
  || { echo "[lists] expected every list enabled"; exit 1; }

echo "[lists] authenticated sync"
SYNC_JSON="$(curl -fsS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  "${BASE_URL}/api/lists/sync?since=0")"

echo "$SYNC_JSON" | node -e '
const j = JSON.parse(require("fs").readFileSync(0, "utf8"));
if (!Number.isFinite(j.revision) || j.revision < 1) {
  console.error("expected revision >= 1", j);
  process.exit(1);
}
if (!Array.isArray(j.entries) || j.entries.length < 1) {
  console.error("expected >= 1 entries", j);
  process.exit(1);
}
const hit = j.entries.find((e) => e.pattern === "0892" && e.active === true);
if (!hit || !j.entries.some((e) => e.pattern === "0162" && e.active === true)) {
  console.error("expected the active 0892 and 0162 prefixes", j.entries.slice(0, 5));
  process.exit(1);
}
if (!hit.attribution || !String(hit.attribution).includes("ARCEP")) {
  console.error("expected ARCEP attribution", hit);
  process.exit(1);
}
if (!hit.sourceDate) {
  console.error("expected sourceDate", hit);
  process.exit(1);
}
console.log(`[lists] sync OK revision=${j.revision} entries=${j.entries.length} sample=${hit.pattern}`);
'

echo "[lists] remove a proposal entry → tombstone"
COOKIE_MEMBER="$(mktemp)"
trap 'rm -f "$COOKIE_JAR" "$COOKIE_MEMBER"' EXIT
USER_EMAIL="${AUTH_ACCEPT_USER_EMAIL:-user@example.com}"
USER_PASSWORD="${AUTH_ACCEPT_USER_PASSWORD:-UserPass123!}"
INVITE_JSON="$(curl -fsS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -H 'content-type: application/json' -X POST "${BASE_URL}/api/invites" -d "{\"email\":\"${USER_EMAIL}\"}")"
INVITE_TOKEN="$(node -e 'process.stdout.write(JSON.parse(process.argv[1]).token)' "$INVITE_JSON")"
curl -fsS -c "$COOKIE_MEMBER" -b "$COOKIE_MEMBER" \
  -H 'content-type: application/json' -X POST "${BASE_URL}/api/auth/sign-up/email" \
  -d "{\"name\":\"User\",\"email\":\"${USER_EMAIL}\",\"password\":\"${USER_PASSWORD}\",\"inviteToken\":\"${INVITE_TOKEN}\"}" >/dev/null

PROPOSAL_JSON="$(curl -fsS -c "$COOKIE_MEMBER" -b "$COOKIE_MEMBER" \
  -H 'content-type: application/json' -X POST "${BASE_URL}/api/proposals" \
  -d '{"pattern":"019900","matchType":"prefix"}')"
PROPOSAL_ID="$(node -e 'process.stdout.write(JSON.parse(process.argv[1]).proposal.id)' "$PROPOSAL_JSON")"
APPROVE_JSON="$(curl -fsS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -X POST "${BASE_URL}/api/proposals/${PROPOSAL_ID}/approve")"
SINCE="$(node -e 'process.stdout.write(String(JSON.parse(process.argv[1]).listRevision))' "$APPROVE_JSON")"
ENTRIES_JSON="$(curl -fsS -c "$COOKIE_JAR" -b "$COOKIE_JAR" "${BASE_URL}/api/admin/list-entries")"
ENTRY_ID="$(node -e '
const j = JSON.parse(process.argv[1]);
const hit = j.entries.find((e) => e.pattern === "019900");
if (!hit?.approvedByEmail || !hit.proposedByEmail || j.memberCount !== 2) { console.error(j); process.exit(2); }
process.stdout.write(hit.id);
' "$ENTRIES_JSON")"

for request in "GET /api/admin/list-entries" "DELETE /api/admin/list-entries/${ENTRY_ID}"; do
  read -r method path <<<"$request"
  status="$(curl -sS -o /dev/null -w '%{http_code}' -c "$COOKIE_MEMBER" -b "$COOKIE_MEMBER" -X "$method" "${BASE_URL}${path}" || true)"
  [[ "$status" == "403" ]] || { echo "[lists] expected 403 for member ${request}, got ${status}"; exit 1; }
done

curl -fsS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -X DELETE "${BASE_URL}/api/admin/list-entries/${ENTRY_ID}" | grep -q '"ok":true'
DELTA_JSON="$(curl -fsS -c "$COOKIE_MEMBER" -b "$COOKIE_MEMBER" "${BASE_URL}/api/lists/sync?since=${SINCE}")"
node -e '
const hit = JSON.parse(process.argv[1]).entries.find((e) => e.pattern === "019900");
if (hit?.active !== false) { console.error("no tombstone", process.argv[1]); process.exit(2); }
console.log("[lists] removal OK (tombstone)");
' "$DELTA_JSON"

echo "[lists] an ARCEP entry cannot be removed"
ARCEP_ID="$(node -e 'process.stdout.write(JSON.parse(process.argv[1]).entries.find((e) => e.source !== "proposal").id)' "$SYNC_JSON")"
status="$(curl -sS -o /dev/null -w '%{http_code}' -c "$COOKIE_JAR" -b "$COOKIE_JAR" -X DELETE "${BASE_URL}/api/admin/list-entries/${ARCEP_ID}" || true)"
[[ "$status" == "409" ]] || { echo "[lists] expected 409 for an ARCEP entry, got ${status}"; exit 1; }

echo "[lists] 0… and 33… spellings are one pattern"
# $1 cookie jar, $2 pattern → proposal id
propose() {
  curl -fsS -c "$1" -b "$1" -H 'content-type: application/json' -X POST "${BASE_URL}/api/proposals" \
    -d "{\"pattern\":\"$2\",\"matchType\":\"prefix\"}" \
    | node -e 'process.stdout.write(JSON.parse(require("fs").readFileSync(0, "utf8")).proposal.id)'
}
# $1 proposal id, $2 approve|reopen → the list revision, "null" when the list did not change
decide() {
  curl -fsS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -X POST "${BASE_URL}/api/proposals/$1/$2" \
    | node -e 'process.stdout.write(String(JSON.parse(require("fs").readFileSync(0, "utf8")).listRevision))'
}
NATIONAL_ID="$(propose "$COOKIE_MEMBER" 019901)"
INTL_ID="$(propose "$COOKIE_JAR" 3319901)"
curl -fsS -c "$COOKIE_JAR" -b "$COOKIE_JAR" "${BASE_URL}/api/proposals?status=pending" | node -e '
const rows = JSON.parse(require("fs").readFileSync(0, "utf8")).proposals.filter((p) => p.pattern.endsWith("19901"));
if (rows.length !== 2 || rows.some((p) => p.proposerCount !== 2)) { console.error(rows); process.exit(2); }
'
decide "$NATIONAL_ID" approve >/dev/null
SINCE="$(decide "$INTL_ID" approve)"
TWIN_ID="$(curl -fsS -c "$COOKIE_JAR" -b "$COOKIE_JAR" "${BASE_URL}/api/admin/list-entries" | node -e '
const rows = JSON.parse(require("fs").readFileSync(0, "utf8")).entries.filter((e) => e.pattern.endsWith("19901"));
if (rows.length !== 1) { console.error(rows); process.exit(2); }
process.stdout.write(rows[0].id);
')"
curl -fsS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -X DELETE "${BASE_URL}/api/admin/list-entries/${TWIN_ID}" >/dev/null
curl -fsS -c "$COOKIE_MEMBER" -b "$COOKIE_MEMBER" "${BASE_URL}/api/lists/sync?since=${SINCE}" | node -e '
const rows = JSON.parse(require("fs").readFileSync(0, "utf8")).entries.filter((e) => e.pattern.endsWith("19901"));
if (rows.length !== 2 || rows.some((e) => e.active !== false)) { console.error("twin still blocks", rows); process.exit(2); }
'
for id in "$NATIONAL_ID" "$INTL_ID"; do
  decide "$id" reopen >/dev/null
done
decide "$NATIONAL_ID" approve >/dev/null
decide "$INTL_ID" approve >/dev/null
[[ "$(decide "$NATIONAL_ID" reopen)" == "null" ]] || { echo "[lists] removed while the other spelling holds"; exit 1; }
[[ "$(decide "$INTL_ID" reopen)" != "null" ]] || { echo "[lists] last undo left an entry"; exit 1; }
echo "[lists] spellings OK"

echo "[lists] named lists: switch off and on, members refused, a seed keeps the choice"
LIST_URL="${BASE_URL}/api/admin/lists/fr-premium-0892"
# $1 true|false → the list revision, "null" when nothing changed
switch_list() {
  curl -fsS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -H 'content-type: application/json' -X PATCH "$LIST_URL" \
    -d "{\"enabled\":$1}" \
    | node -e 'process.stdout.write(String(JSON.parse(require("fs").readFileSync(0, "utf8")).listRevision))'
}
# $1 since → sync body
sync_since() { curl -fsS -c "$COOKIE_MEMBER" -b "$COOKIE_MEMBER" "${BASE_URL}/api/lists/sync?since=$1"; }
# $1 sync body, $2 expected: on | off | absent (the 0892 entry)
expect_premium() {
  node -e '
  const [body, expected] = process.argv.slice(1);
  const j = JSON.parse(body);
  const hit = j.entries.find((e) => e.pattern === "0892");
  const state = !hit ? "absent" : hit.active ? "on" : "off";
  const named = j.lists.find((l) => l.slug === "fr-premium-0892");
  if (state !== expected || !named) { console.error(expected, state, j.lists, hit); process.exit(2); }
  ' "$1" "$2"
}
for request in "GET ${BASE_URL}/api/admin/lists" "PATCH ${LIST_URL}"; do
  read -r method url <<<"$request"
  status="$(curl -sS -o /dev/null -w '%{http_code}' -c "$COOKIE_MEMBER" -b "$COOKIE_MEMBER" \
    -H 'content-type: application/json' -X "$method" -d '{"enabled":false}' "$url" || true)"
  [[ "$status" == "403" ]] || { echo "[lists] expected 403 for member ${request}, got ${status}"; exit 1; }
done
curl -fsS -c "$COOKIE_JAR" -b "$COOKIE_JAR" "${BASE_URL}/api/admin/lists" | node -e '
const rows = JSON.parse(require("fs").readFileSync(0, "utf8")).lists;
const hit = rows.find((l) => l.slug === "fr-premium-0892");
if (rows.length !== 3 || !hit?.enabled || hit.entryCount < 1 || !hit.licence || !hit.attribution || !hit.sourceDate) { console.error(rows); process.exit(2); }
'
[[ "$(switch_list true)" == "null" ]] || { echo "[lists] same value must change nothing"; exit 1; }
BEFORE="$(sync_since 0 | node -e 'process.stdout.write(String(JSON.parse(require("fs").readFileSync(0, "utf8")).revision))')"
OFF_REVISION="$(switch_list false)"
[[ "$OFF_REVISION" == "$((BEFORE + 1))" ]] || { echo "[lists] expected one revision bump, got ${OFF_REVISION}"; exit 1; }
expect_premium "$(sync_since "$BEFORE")" off
expect_premium "$(sync_since 0)" absent
DATABASE_URL="$DATABASE_URL" pnpm --filter @nmcc/db lists:seed >/dev/null
expect_premium "$(sync_since 0)" absent
switch_list true >/dev/null
expect_premium "$(sync_since "$OFF_REVISION")" on
expect_premium "$(sync_since 0)" on
sync_since 0 | node -e '
if (JSON.parse(require("fs").readFileSync(0, "utf8")).entries.some((e) => e.pattern === "019900")) {
  console.error("a removed entry came back"); process.exit(2);
}
'
echo "[lists] named lists OK"

echo "[lists] done"
