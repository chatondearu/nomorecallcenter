#!/usr/bin/env bash
# Stats acceptance (Slice 4): two users ingest → personal vs instance differ; non-admin cannot read live feed
# Recorded reveal (ADR-011): a reveal writes one record, the feed shows it, a member writes none, fail closed
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

API_PORT="${API_PORT:-3017}"
POSTGRES_PORT="${POSTGRES_PORT:-5437}"
DATABASE_URL="${DATABASE_URL:-postgresql://nmcc:nmcc@localhost:${POSTGRES_PORT}/nmcc}"
BASE_URL="http://127.0.0.1:${API_PORT}"
COOKIE_ADMIN="$(mktemp)"
COOKIE_USER="$(mktemp)"
trap 'rm -f "$COOKIE_ADMIN" "$COOKIE_USER"' EXIT

ADMIN_EMAIL="${AUTH_ACCEPT_ADMIN_EMAIL:-admin@example.com}"
ADMIN_PASSWORD="${AUTH_ACCEPT_ADMIN_PASSWORD:-AdminPass123!}"
USER_EMAIL="${AUTH_ACCEPT_USER_EMAIL:-user@example.com}"
USER_PASSWORD="${AUTH_ACCEPT_USER_PASSWORD:-UserPass123!}"
HASH_A="$(printf 'a%.0s' {1..64})"
HASH_B="$(printf 'b%.0s' {1..64})"

export API_PORT POSTGRES_PORT
export BETTER_AUTH_URL="${BETTER_AUTH_URL:-http://localhost:${API_PORT}}"
export EVENTS_RETENTION_DAYS="${EVENTS_RETENTION_DAYS:-90}"
export NUMBER_HASH_SECRET="${NUMBER_HASH_SECRET:-acceptance-number-hash-secret}"

psql_scalar() {
  docker compose exec -T postgres psql -U nmcc -d nmcc -v ON_ERROR_STOP=1 -tAc "$1"
}

# Count of reveal records (ADR-011); optional SQL where clause.
reveal_count() {
  psql_scalar "select count(*) from number_reveals ${1:-}"
}

echo "[stats] wiping compose volumes for a clean instance"
docker compose down -v >/dev/null 2>&1 || true

echo "[stats] docker compose up -d --build (API_PORT=${API_PORT} POSTGRES_PORT=${POSTGRES_PORT})"
docker compose up -d --build

echo "[stats] waiting for API health"
for i in $(seq 1 60); do
  if curl -fsS "${BASE_URL}/api/health" | grep -q '"ok":true'; then
    echo "[stats] health OK"
    break
  fi
  if [[ "$i" -eq 60 ]]; then
    echo "[stats] health check failed"
    docker compose logs api postgres || true
    exit 1
  fi
  sleep 2
done

echo "[stats] drizzle migrate"
DATABASE_URL="$DATABASE_URL" pnpm --filter @nmcc/db drizzle:migrate

echo "[stats] register bootstrap admin"
curl -fsS -c "$COOKIE_ADMIN" -b "$COOKIE_ADMIN" \
  -H 'content-type: application/json' \
  -X POST "${BASE_URL}/api/auth/sign-up/email" \
  -d "{\"name\":\"Admin\",\"email\":\"${ADMIN_EMAIL}\",\"password\":\"${ADMIN_PASSWORD}\"}" \
  | grep -q "$ADMIN_EMAIL"

echo "[stats] create invite + register member"
INVITE_JSON="$(curl -fsS -c "$COOKIE_ADMIN" -b "$COOKIE_ADMIN" \
  -H 'content-type: application/json' \
  -X POST "${BASE_URL}/api/invites" \
  -d "{\"email\":\"${USER_EMAIL}\"}")"
INVITE_TOKEN="$(node -e 'const j=JSON.parse(process.argv[1]); if (!j.token) process.exit(2); process.stdout.write(j.token)' "$INVITE_JSON")"

curl -fsS -c "$COOKIE_USER" -b "$COOKIE_USER" \
  -H 'content-type: application/json' \
  -X POST "${BASE_URL}/api/auth/sign-up/email" \
  -d "{\"name\":\"User\",\"email\":\"${USER_EMAIL}\",\"password\":\"${USER_PASSWORD}\",\"inviteToken\":\"${INVITE_TOKEN}\"}" \
  | grep -q "$USER_EMAIL"

echo "[stats] reject clear full number"
HTTP_CLEAR="$(curl -sS -o /tmp/nmcc-stats-clear.json -w '%{http_code}' \
  -c "$COOKIE_USER" -b "$COOKIE_USER" \
  -H 'content-type: application/json' \
  -X POST "${BASE_URL}/api/events" \
  -d '{"prefix":"0612345678","action":"blocked"}' || true)"
if [[ "$HTTP_CLEAR" != "400" ]]; then
  echo "[stats] expected 400 for clear number prefix, got HTTP ${HTTP_CLEAR}"
  cat /tmp/nmcc-stats-clear.json || true
  exit 1
fi
echo "[stats] clear full number rejected (HTTP 400)"

echo "[stats] member ingests blocked + allowed"
curl -fsS -c "$COOKIE_USER" -b "$COOKIE_USER" \
  -H 'content-type: application/json' \
  -X POST "${BASE_URL}/api/events" \
  -d "{\"prefix\":\"0892\",\"hash\":\"${HASH_A}\",\"action\":\"blocked\"}" \
  | grep -q '"action":"blocked"'

curl -fsS -c "$COOKIE_USER" -b "$COOKIE_USER" \
  -H 'content-type: application/json' \
  -X POST "${BASE_URL}/api/events" \
  -d "{\"prefix\":\"0899\",\"action\":\"allowed\"}" \
  | grep -q '"action":"allowed"'

echo "[stats] admin ingests screened"
curl -fsS -c "$COOKIE_ADMIN" -b "$COOKIE_ADMIN" \
  -H 'content-type: application/json' \
  -X POST "${BASE_URL}/api/events" \
  -d "{\"prefix\":\"0892\",\"hash\":\"${HASH_B}\",\"action\":\"screened\"}" \
  | grep -q '"action":"screened"'

echo "[stats] personal stats for member (blocked=1, allowed=1, no admin screened)"
ME_JSON="$(curl -fsS -c "$COOKIE_USER" -b "$COOKIE_USER" "${BASE_URL}/api/stats/me")"
node -e '
const j = JSON.parse(process.argv[1]);
const c = j.counters?.["7d"];
if (!c || c.blocked !== 1 || c.allowed !== 1 || c.screened !== 0) {
  console.error("personal counters mismatch", j); process.exit(2);
}
if (!Array.isArray(j.topPrefixes) || !j.topPrefixes.some((p) => p.prefix === "0892")) {
  console.error("expected top prefix 0892", j); process.exit(2);
}
if (!Array.isArray(j.recent) || j.recent.length < 2) {
  console.error("expected personal recent history", j); process.exit(2);
}
if (j.recent.some((e) => e.userId)) {
  console.error("personal recent must not expose userId", j); process.exit(2);
}
console.log("[stats] personal OK", c);
' "$ME_JSON"

echo "[stats] instance aggregates include both users"
INST_JSON="$(curl -fsS -c "$COOKIE_USER" -b "$COOKIE_USER" "${BASE_URL}/api/stats/instance")"
node -e '
const j = JSON.parse(process.argv[1]);
const c = j.counters?.["7d"];
if (!c || c.blocked !== 1 || c.allowed !== 1 || c.screened !== 1) {
  console.error("instance counters mismatch (personal vs instance must differ)", j); process.exit(2);
}
if (j.proposalFunnel != null || j.eventVolume != null) {
  console.error("member must not get admin extras", j); process.exit(2);
}
if ((j.recent || []).some((e) => e.userId)) {
  console.error("instance recent must omit userId for members", j); process.exit(2);
}
console.log("[stats] instance (member) OK", c);
' "$INST_JSON"

echo "[stats] admin instance extras"
ADMIN_INST="$(curl -fsS -c "$COOKIE_ADMIN" -b "$COOKIE_ADMIN" "${BASE_URL}/api/stats/instance")"
node -e '
const j = JSON.parse(process.argv[1]);
if (!j.proposalFunnel || typeof j.eventVolume !== "number" || j.eventVolume < 3) {
  console.error("admin extras missing", j); process.exit(2);
}
console.log("[stats] admin instance OK volume=" + j.eventVolume);
' "$ADMIN_INST"

echo "[stats] member cannot read live feed"
HTTP_FEED="$(curl -sS -o /tmp/nmcc-stats-feed.json -w '%{http_code}' \
  -c "$COOKIE_USER" -b "$COOKIE_USER" \
  "${BASE_URL}/api/admin/events/feed" || true)"
if [[ "$HTTP_FEED" != "403" ]]; then
  echo "[stats] expected 403 for member feed, got HTTP ${HTTP_FEED}"
  cat /tmp/nmcc-stats-feed.json || true
  exit 1
fi
echo "[stats] member feed rejected (HTTP 403)"

echo "[stats] admin live feed"
FEED_JSON="$(curl -fsS -c "$COOKIE_ADMIN" -b "$COOKIE_ADMIN" "${BASE_URL}/api/admin/events/feed?limit=10")"
node -e '
const j = JSON.parse(process.argv[1]);
if (!Array.isArray(j.events) || j.events.length < 3) {
  console.error("expected >=3 feed events", j); process.exit(2);
}
const e = j.events[0];
if (!e.action || !e.userId || !e.occurredAt) {
  console.error("feed event shape", e); process.exit(2);
}
if (e.prefix == null && e.hash == null) {
  console.error("feed needs prefix or hash", e); process.exit(2);
}
console.log("[stats] admin feed OK count=" + j.events.length);
' "$FEED_JSON"

echo "[stats] admin feed: member e-mail, action and member filters"
MEMBER_ID="$(psql_scalar "select id from auth.users where email = '${USER_EMAIL}'")"
for CASE in "action=blocked:1" "userId=${MEMBER_ID}:2" "action=screened&userId=${MEMBER_ID}:0"; do
  FILTER_JSON="$(curl -fsS -c "$COOKIE_ADMIN" -b "$COOKIE_ADMIN" "${BASE_URL}/api/admin/events/feed?${CASE%:*}")"
  node -e '
const j = JSON.parse(process.argv[1]);
const [query, count] = process.argv[2].split(":");
const params = new URLSearchParams(query);
const member = process.argv[3];
const ok = (e) => (!params.has("action") || e.action === params.get("action"))
  && (!params.has("userId") || (e.userId === params.get("userId") && e.memberEmail === member));
if (j.events.length !== Number(count) || !j.events.every((e) => e.memberEmail && ok(e))) {
  console.error("feed filter " + query, j); process.exit(2);
}
' "$FILTER_JSON" "$CASE" "$USER_EMAIL"
done
for BAD in "action=nope" "userId=nope"; do
  HTTP_BAD="$(curl -sS -o /tmp/nmcc-stats-feed.json -w '%{http_code}' \
    -c "$COOKIE_ADMIN" -b "$COOKIE_ADMIN" "${BASE_URL}/api/admin/events/feed?${BAD}" || true)"
  if [[ "$HTTP_BAD" != "400" ]]; then
    echo "[stats] expected 400 for feed?${BAD}, got HTTP ${HTTP_BAD}"
    exit 1
  fi
done
echo "[stats] feed filters OK"

echo "[stats] ingest clear number; member reads hash only"
CLEAR_NUMBER="0612345678"
NORMALIZED="33612345678"
SHA_HASH="$(node -e 'const c=require("crypto"); process.stdout.write(c.createHash("sha256").update(process.argv[1]).digest("hex"))' "$NORMALIZED")"
EXPECT_HASH="$(node -e 'const c=require("crypto"); process.stdout.write(c.createHmac("sha256",process.env.NUMBER_HASH_SECRET).update(process.argv[1]).digest("hex"))' "$SHA_HASH")"
INGEST_JSON="$(curl -fsS -c "$COOKIE_USER" -b "$COOKIE_USER" \
  -H 'content-type: application/json' \
  -X POST "${BASE_URL}/api/events" \
  -d "{\"number\":\"${CLEAR_NUMBER}\",\"action\":\"blocked\"}")"
EVENT_ID="$(node -e '
const j = JSON.parse(process.argv[1]);
const hash = process.argv[2];
const clear = process.argv[3];
const normalized = process.argv[4];
if (j.event?.hash !== hash) { console.error("hash mismatch", j); process.exit(2); }
if (j.event.number || j.event.callerNumber) {
  console.error("clear number leaked on ingest", j); process.exit(2);
}
process.stdout.write(j.event.id);
' "$INGEST_JSON" "$EXPECT_HASH" "$CLEAR_NUMBER" "$NORMALIZED")"

ME_AFTER="$(curl -fsS -c "$COOKIE_USER" -b "$COOKIE_USER" "${BASE_URL}/api/stats/me")"
node -e '
const j = JSON.parse(process.argv[1]);
const id = process.argv[2];
const clear = process.argv[3];
const normalized = process.argv[4];
const hit = (j.recent || []).find((e) => e.id === id);
if (!hit || hit.hash !== process.argv[5] || hit.number || hit.callerNumber) {
  console.error("member recent shape", hit); process.exit(2);
}
void clear; void normalized;
console.log("[stats] member GET has hash only");
' "$ME_AFTER" "$EVENT_ID" "$CLEAR_NUMBER" "$NORMALIZED" "$EXPECT_HASH"

echo "[stats] a hash stored before #108 is keyed by migrate, and groups with new ones"
psql_scalar "update call_events set number_hash = '${SHA_HASH}', number_hash_keyed = false where id = '${EVENT_ID}'" >/dev/null
DATABASE_URL="$DATABASE_URL" pnpm --filter @nmcc/db drizzle:migrate
if [[ "$(psql_scalar "select number_hash from call_events where id = '${EVENT_ID}' and number_hash_keyed")" != "$EXPECT_HASH" ]]; then
  echo "[stats] expected the stored hash to be keyed"
  exit 1
fi
echo "[stats] stored hash keyed"

echo "[stats] member cannot reveal"
HTTP_REVEAL="$(curl -sS -o /tmp/nmcc-stats-reveal-member.json -w '%{http_code}' \
  -c "$COOKIE_USER" -b "$COOKIE_USER" \
  -X POST "${BASE_URL}/api/admin/events/${EVENT_ID}/reveal" || true)"
if [[ "$HTTP_REVEAL" != "403" ]]; then
  echo "[stats] expected 403 for member reveal, got HTTP ${HTTP_REVEAL}"
  cat /tmp/nmcc-stats-reveal-member.json || true
  exit 1
fi
if [[ "$(reveal_count)" != "0" ]]; then
  echo "[stats] a refused reveal must not write a record"
  exit 1
fi
echo "[stats] member reveal rejected (HTTP 403), no record"

echo "[stats] admin reveal returns the clear number and records it (ADR-011)"
REVEAL_JSON="$(curl -fsS -c "$COOKIE_ADMIN" -b "$COOKIE_ADMIN" \
  -X POST "${BASE_URL}/api/admin/events/${EVENT_ID}/reveal")"
node -e '
const j = JSON.parse(process.argv[1]);
const normalized = process.argv[2];
if (j.number !== normalized) { console.error("reveal mismatch", j); process.exit(2); }
console.log("[stats] admin reveal OK");
' "$REVEAL_JSON" "$NORMALIZED"
if [[ "$(reveal_count "where event_id = '${EVENT_ID}' and admin_user_id is not null and member_user_id is not null")" != "1" ]]; then
  echo "[stats] expected one number_reveals row for the revealed event"
  exit 1
fi
REVEAL_ROWS="$(psql_scalar "select row_to_json(r)::text from number_reveals r")"
if [[ "$REVEAL_ROWS" == *"$NORMALIZED"* || "$REVEAL_ROWS" == *"$EXPECT_HASH"* ]]; then
  echo "[stats] the reveal record must hold neither the clear number nor its hash"
  exit 1
fi
echo "[stats] reveal recorded, no clear number in the record"

echo "[stats] admin feed still omits the clear number"
FEED_AFTER="$(curl -fsS -c "$COOKIE_ADMIN" -b "$COOKIE_ADMIN" "${BASE_URL}/api/admin/events/feed?limit=20")"
node -e '
const j = JSON.parse(process.argv[1]);
const id = process.argv[2];
const clear = process.argv[3];
const normalized = process.argv[4];
const hit = (j.events || []).find((e) => e.id === id);
if (!hit || hit.number || hit.callerNumber) { console.error("feed leaked fields", hit); process.exit(2); }
if (hit.hash !== process.argv[5]) { console.error("feed hash", hit); process.exit(2); }
void clear; void normalized;
const by = process.argv[6];
if (!hit.reveal || hit.reveal.by !== by || Number.isNaN(Date.parse(hit.reveal.at))) {
  console.error("feed reveal field", hit); process.exit(2);
}
const others = j.events.filter((e) => e.id !== id);
if (!others.length || others.some((e) => e.reveal !== null)) {
  console.error("unrevealed events must carry reveal: null", others); process.exit(2);
}
console.log("[stats] admin feed hash-only OK, reveal shown by " + hit.reveal.by);
' "$FEED_AFTER" "$EVENT_ID" "$CLEAR_NUMBER" "$NORMALIZED" "$EXPECT_HASH" "$ADMIN_EMAIL"

echo "[stats] reveal records older than 12 months are purged"
psql_scalar "insert into number_reveals (event_id, revealed_at) values (gen_random_uuid(), now() - interval '366 days')" >/dev/null
curl -fsS -c "$COOKIE_ADMIN" -b "$COOKIE_ADMIN" "${BASE_URL}/api/admin/events/feed?limit=1" >/dev/null
if [[ "$(reveal_count)" != "1" ]]; then
  echo "[stats] expected the 366-day-old reveal record to be purged and the recent one kept"
  exit 1
fi
echo "[stats] reveal purge OK"

echo "[stats] reveal fails closed when the record cannot be written"
psql_scalar "alter table number_reveals rename to number_reveals_off" >/dev/null
HTTP_CLOSED="$(curl -sS -o /tmp/nmcc-stats-reveal-closed.json -w '%{http_code}' \
  -c "$COOKIE_ADMIN" -b "$COOKIE_ADMIN" \
  -X POST "${BASE_URL}/api/admin/events/${EVENT_ID}/reveal" || true)"
psql_scalar "alter table number_reveals_off rename to number_reveals" >/dev/null
if [[ "$HTTP_CLOSED" != "500" ]] || grep -q "\"number\"\|$NORMALIZED" /tmp/nmcc-stats-reveal-closed.json; then
  echo "[stats] expected HTTP 500 and no number when the record cannot be written, got HTTP ${HTTP_CLOSED}"
  cat /tmp/nmcc-stats-reveal-closed.json || true
  exit 1
fi
echo "[stats] reveal failed closed (HTTP 500, no number)"

echo "[stats] done"
