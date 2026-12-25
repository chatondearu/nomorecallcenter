#!/usr/bin/env bash
# Auth acceptance: compose → bootstrap admin → invite → second user → reject open signup
# → account export and deletion, both modes
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

# Ports and URLs from .env. A variable already in the environment wins, as with compose.
if [[ -f .env ]]; then
  caller_env="$(export -p)"
  set -a
  # shellcheck disable=SC1091
  source .env
  set +a
  eval "$caller_env"
fi

API_PORT="${API_PORT:-3000}"
POSTGRES_PORT="${POSTGRES_PORT:-5432}"
DATABASE_URL="${DATABASE_URL:-postgresql://nmcc:nmcc@localhost:${POSTGRES_PORT}/nmcc}"
BASE_URL="http://127.0.0.1:${API_PORT}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT
# The API refuses events without it.
export NUMBER_HASH_SECRET="${NUMBER_HASH_SECRET:-acceptance-number-hash-secret}"
# Better Auth refuses a signed-in request from another origin.
ORIGIN="${BETTER_AUTH_URL:-http://localhost:3000}"

ADMIN_EMAIL="${AUTH_ACCEPT_ADMIN_EMAIL:-admin@example.com}"
ADMIN_PASSWORD="${AUTH_ACCEPT_ADMIN_PASSWORD:-AdminPass123!}"
USER_EMAIL="${AUTH_ACCEPT_USER_EMAIL:-user@example.com}"
USER_PASSWORD="${AUTH_ACCEPT_USER_PASSWORD:-UserPass123!}"

echo "[auth] wiping compose volumes for a clean instance"
docker compose down -v >/dev/null 2>&1 || true

echo "[auth] docker compose up -d --build"
docker compose up -d --build

echo "[auth] waiting for API health"
for i in $(seq 1 60); do
  if curl -fsS "${BASE_URL}/api/health" | grep -q '"ok":true'; then
    echo "[auth] health OK"
    break
  fi
  if [[ "$i" -eq 60 ]]; then
    echo "[auth] health check failed"
    docker compose logs api postgres || true
    exit 1
  fi
  sleep 2
done

echo "[auth] drizzle migrate"
DATABASE_URL="$DATABASE_URL" pnpm --filter @nmcc/db drizzle:migrate

# expect_needs_setup <true|false>: what the admin reads to choose setup or sign-in.
expect_needs_setup() {
  local read
  read="$(curl -fsS "${BASE_URL}/api/setup")"
  [[ "$read" == "{\"needsSetup\":$1}" ]] || { echo "[auth] /api/setup: expected needsSetup $1, got ${read}"; exit 1; }
}

echo "[auth] an empty instance needs setup"
expect_needs_setup true

# Racing sign-ups on the real Postgres lock. A reserved address closes the race by itself.
if [[ -z "${BOOTSTRAP_ADMIN_EMAIL:-}" ]]; then
  echo "[auth] simultaneous first sign-ups create one account"
  RACE="$(for i in 1 2 3 4 5 6; do
    curl -sS -o /dev/null -w '%{http_code}\n' -H 'content-type: application/json' \
      -X POST "${BASE_URL}/api/auth/sign-up/email" \
      -d "{\"name\":\"Race\",\"email\":\"race${i}@example.com\",\"password\":\"RacePass123!\"}" &
  done; wait)"
  [[ "$(grep -c '^200$' <<<"$RACE")" == "1" && "$(grep -c '^403$' <<<"$RACE")" == "5" ]] \
    || { echo "[auth] race: expected one 200 and five 403, got: ${RACE}"; exit 1; }
  # Back to an empty instance for the steps below.
  docker compose exec -T postgres sh -c 'psql -q -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "truncate auth.users cascade"'
  expect_needs_setup true
fi

echo "[auth] register bootstrap admin"
SIGNUP_ADMIN="$(curl -fsS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -H 'content-type: application/json' \
  -X POST "${BASE_URL}/api/auth/sign-up/email" \
  -d "{\"name\":\"Admin\",\"email\":\"${ADMIN_EMAIL}\",\"password\":\"${ADMIN_PASSWORD}\"}")"
echo "$SIGNUP_ADMIN" | grep -q "$ADMIN_EMAIL"
expect_needs_setup false

echo "[auth] session /api/me as admin"
ME_ADMIN="$(curl -fsS -c "$COOKIE_JAR" -b "$COOKIE_JAR" "${BASE_URL}/api/me")"
echo "$ME_ADMIN" | grep -q '"role":"admin"'

echo "[auth] reject open signup without invite"
HTTP_OPEN="$(curl -sS -o /tmp/nmcc-open-signup.json -w '%{http_code}' \
  -H 'content-type: application/json' \
  -X POST "${BASE_URL}/api/auth/sign-up/email" \
  -d '{"name":"Nope","email":"open@example.com","password":"OpenPass123!"}' || true)"
if [[ "$HTTP_OPEN" != "403" && "$HTTP_OPEN" != "400" ]]; then
  echo "[auth] expected forbidden open signup, got HTTP ${HTTP_OPEN}"
  cat /tmp/nmcc-open-signup.json || true
  exit 1
fi
echo "[auth] open signup rejected (HTTP ${HTTP_OPEN})"

echo "[auth] create invite"
INVITE_JSON="$(curl -fsS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -H 'content-type: application/json' \
  -X POST "${BASE_URL}/api/invites" \
  -d "{\"email\":\"${USER_EMAIL}\"}")"
INVITE_TOKEN="$(node -e 'const j=JSON.parse(process.argv[1]); if (!j.token) process.exit(2); process.stdout.write(j.token)' "$INVITE_JSON")"

COOKIE_USER="$(mktemp)"
BODY="$(mktemp)"
HEADERS="$(mktemp)"
trap 'rm -f "$COOKIE_JAR" "$COOKIE_USER" "$BODY" "$HEADERS"' EXIT

echo "[auth] invite url opens the join page"
echo "$INVITE_JSON" | grep -qF "/rejoindre?invitation=${INVITE_TOKEN}\""

# expect_read <token> <status>
expect_read() {
  local status
  status="$(curl -sS -o "$BODY" -w '%{http_code}' "${BASE_URL}/api/invites/by-token/$1")"
  [[ "$status" == "$2" ]] || { echo "[auth] read invite: expected HTTP $2, got ${status}"; cat "$BODY"; exit 1; }
}

# expect_refusal <status> <body fragment> <json body>: what `/rejoindre` maps to French messages
# (app/utils/signup-errors.ts). The hooks of server/lib/auth.ts send a message and no code.
expect_refusal() {
  local status
  status="$(curl -sS -o "$BODY" -w '%{http_code}' -H 'content-type: application/json' \
    -X POST "${BASE_URL}/api/auth/sign-up/email" -d "$3")"
  if [[ "$status" != "$1" ]] || ! grep -qF "$2" "$BODY"; then
    echo "[auth] expected HTTP $1 $2, got HTTP ${status}"
    cat "$BODY"
    exit 1
  fi
}

echo "[auth] read the invite without a session"
expect_read "$INVITE_TOKEN" 200
grep -qF "\"email\":\"${USER_EMAIL}\"" "$BODY"
grep -q '"expiresAt":"' "$BODY"
expect_read "unknown-token" 404

# expect_page <path> <text of the server-rendered page>
expect_page() {
  curl -fsS -D "$HEADERS" -o "$BODY" "${BASE_URL}$1"
  grep -qF "$2" "$BODY" || { echo "[auth] $1: missing '$2'"; exit 1; }
}

echo "[auth] join page: form, invalid state, headers"
expect_page "/rejoindre?invitation=${INVITE_TOKEN}" 'Rejoindre cette instance'
grep -qF "$USER_EMAIL" "$BODY"
grep -qi '^referrer-policy: no-referrer' "$HEADERS"
grep -qi '^x-robots-tag: noindex' "$HEADERS"
expect_page "/rejoindre?invitation=unknown-token" 'plus valable'
expect_page "/rejoindre" 'plus valable'

echo "[auth] refusals on a valid invite"
expect_refusal 403 '"message":"Invite email does not match registration email"' \
  "{\"name\":\"X\",\"email\":\"other@example.com\",\"password\":\"OtherPass123!\",\"inviteToken\":\"${INVITE_TOKEN}\"}"
expect_refusal 400 '"code":"PASSWORD_TOO_SHORT"' \
  "{\"name\":\"X\",\"email\":\"${USER_EMAIL}\",\"password\":\"short\",\"inviteToken\":\"${INVITE_TOKEN}\"}"
OPEN_INVITE_JSON="$(curl -fsS -b "$COOKIE_JAR" -H 'content-type: application/json' -X POST "${BASE_URL}/api/invites" -d '{}')"
OPEN_TOKEN="$(node -e 'process.stdout.write(JSON.parse(process.argv[1]).token)' "$OPEN_INVITE_JSON")"
expect_refusal 422 '"code":"USER_ALREADY_EXISTS_USE_ANOTHER_EMAIL"' \
  "{\"name\":\"X\",\"email\":\"${ADMIN_EMAIL}\",\"password\":\"OtherPass123!\",\"inviteToken\":\"${OPEN_TOKEN}\"}"

echo "[auth] register invited user"
SIGNUP_USER="$(curl -fsS -c "$COOKIE_USER" -b "$COOKIE_USER" \
  -H 'content-type: application/json' \
  -X POST "${BASE_URL}/api/auth/sign-up/email" \
  -d "{\"name\":\"User\",\"email\":\"${USER_EMAIL}\",\"password\":\"${USER_PASSWORD}\",\"inviteToken\":\"${INVITE_TOKEN}\"}")"
echo "$SIGNUP_USER" | grep -q "$USER_EMAIL"

ME_USER="$(curl -fsS -c "$COOKIE_USER" -b "$COOKIE_USER" "${BASE_URL}/api/me")"
echo "$ME_USER" | grep -q '"role":"user"'

echo "[auth] a used invite reads as gone"
expect_read "$INVITE_TOKEN" 404

expect_refusal 403 '"message":"Invite not found, used, or expired"' \
  "{\"name\":\"X\",\"email\":\"late@example.com\",\"password\":\"LatePass123!\",\"inviteToken\":\"${INVITE_TOKEN}\"}"

echo "[auth] reject reused invite"
HTTP_REUSE="$(curl -sS -o /tmp/nmcc-reuse-invite.json -w '%{http_code}' \
  -H 'content-type: application/json' \
  -X POST "${BASE_URL}/api/auth/sign-up/email" \
  -d "{\"name\":\"Reuse\",\"email\":\"reuse@example.com\",\"password\":\"ReusePass123!\",\"inviteToken\":\"${INVITE_TOKEN}\"}" || true)"
if [[ "$HTTP_REUSE" != "403" && "$HTTP_REUSE" != "400" ]]; then
  echo "[auth] expected forbidden reused invite, got HTTP ${HTTP_REUSE}"
  cat /tmp/nmcc-reuse-invite.json || true
  exit 1
fi
echo "[auth] reused invite rejected (HTTP ${HTTP_REUSE})"

# expect_status <status> <cookie jar> <method> <path>
expect_status() {
  local status
  status="$(curl -sS -o "$BODY" -w '%{http_code}' -b "$2" -X "$3" "${BASE_URL}$4")"
  [[ "$status" == "$1" ]] || { echo "[auth] $3 $4: expected HTTP $1, got ${status}"; cat "$BODY"; exit 1; }
}

# invite_field <email> <field>: from the last listed invitations in $BODY
invite_field() {
  node -e 'const { invites } = JSON.parse(require("fs").readFileSync(process.argv[1], "utf8")); const found = invites.find(i => i.email === process.argv[2]); if (!found) process.exit(2); process.stdout.write(String(found[process.argv[3]]))' "$BODY" "$1" "$2"
}

echo "[auth] members list"
expect_status 200 "$COOKIE_JAR" GET /api/admin/members
grep -qF "\"email\":\"${USER_EMAIL}\",\"role\":\"user\"" "$BODY"

echo "[auth] a created invitation is listed as pending with its url"
PENDING_JSON="$(curl -fsS -b "$COOKIE_JAR" -H 'content-type: application/json' -X POST "${BASE_URL}/api/invites" -d '{"email":"revoke@example.com"}')"
PENDING_TOKEN="$(node -e 'process.stdout.write(JSON.parse(process.argv[1]).token)' "$PENDING_JSON")"
expect_status 200 "$COOKIE_JAR" GET /api/invites
[[ "$(invite_field revoke@example.com state)" == "pending" ]]
[[ "$(invite_field revoke@example.com url)" == *"/rejoindre?invitation=${PENDING_TOKEN}" ]]
[[ "$(invite_field "$USER_EMAIL" state)" == "used" ]]
[[ "$(invite_field "$USER_EMAIL" url)" == "null" ]]
PENDING_ID="$(invite_field revoke@example.com id)"
USED_ID="$(invite_field "$USER_EMAIL" id)"

echo "[auth] the list is not cacheable, a malformed recipient is refused"
curl -fsS -D "$HEADERS" -o /dev/null -b "$COOKIE_JAR" "${BASE_URL}/api/invites"
grep -qi '^cache-control: no-store' "$HEADERS"
HTTP_BAD_EMAIL="$(curl -sS -o "$BODY" -w '%{http_code}' -b "$COOKIE_JAR" -H 'content-type: application/json' -X POST "${BASE_URL}/api/invites" -d '{"email":"not-an-address"}')"
[[ "$HTTP_BAD_EMAIL" == "400" ]] || { echo "[auth] malformed email: expected HTTP 400, got ${HTTP_BAD_EMAIL}"; exit 1; }

echo "[auth] a member cannot list or revoke"
expect_status 403 "$COOKIE_USER" GET /api/admin/members
expect_status 403 "$COOKIE_USER" GET /api/invites
expect_status 403 "$COOKIE_USER" DELETE "/api/invites/${PENDING_ID}"

echo "[auth] revoke"
expect_read "$PENDING_TOKEN" 200
expect_status 200 "$COOKIE_JAR" DELETE "/api/invites/${PENDING_ID}"
expect_read "$PENDING_TOKEN" 404
expect_status 404 "$COOKIE_JAR" DELETE "/api/invites/${PENDING_ID}"
expect_status 409 "$COOKIE_JAR" DELETE "/api/invites/${USED_ID}"

# send <status> <cookie jar> <method> <path> <json body>: the answer is left in $BODY
send() {
  local status
  status="$(curl -sS -o "$BODY" -w '%{http_code}' -b "$2" -c "$2" \
    -H 'content-type: application/json' -H "origin: ${ORIGIN}" -X "$3" "${BASE_URL}$4" -d "$5")"
  [[ "$status" == "$1" ]] || { echo "[auth] $3 $4: expected HTTP $1, got ${status}"; cat "$BODY"; exit 1; }
}

# json <expression on j>: read from the JSON in $BODY
json() {
  node -e 'const j = JSON.parse(require("fs").readFileSync(process.argv[1], "utf8")); process.stdout.write(String(eval(process.argv[2])))' "$BODY" "$1"
}

# sql <query>: one value from the instance database
sql() {
  docker compose exec -T postgres sh -c 'psql -qtA -U "$POSTGRES_USER" -d "$POSTGRES_DB"' <<<"$1"
}

# rows_of <user id> <email>: what the database still holds about an account
rows_of() {
  sql "select (select count(*) from auth.users where id = '$1')
    + (select count(*) from auth.sessions where user_id = '$1')
    + (select count(*) from auth.accounts where user_id = '$1')
    + (select count(*) from auth.verifications where lower(identifier) = lower('$2'))
    + (select count(*) from call_events where user_id = '$1')
    + (select count(*) from personal_rules where user_id = '$1')
    + (select count(*) from proposals where proposed_by = '$1' or reviewed_by = '$1')
    + (select count(*) from number_reveals where member_user_id = '$1' or admin_user_id = '$1')
    + (select count(*) from invites where used_by_user_id = '$1' or lower(email) = lower('$2'))"
}

expect_status 200 "$COOKIE_USER" GET /api/me
USER_ID="$(json j.user.id)"
expect_status 200 "$COOKIE_JAR" GET /api/me
ADMIN_ID="$(json j.user.id)"
PASSWORD_BODY="{\"password\":\"${USER_PASSWORD}\"}"
ADMIN_PASSWORD_BODY="{\"password\":\"${ADMIN_PASSWORD}\"}"

echo "[auth] account: data for the export and the cascade"
send 200 "$COOKIE_JAR" POST /api/events '{"number":"0199000999","prefix":"33199000","action":"blocked"}'
send 200 "$COOKIE_JAR" POST /api/rules '{"pattern":"0199000998","matchType":"exact","ttlPreset":"permanent"}'
send 200 "$COOKIE_USER" POST /api/events '{"number":"0199000142","prefix":"33199000","action":"blocked"}'
EVENT_ID="$(json j.event.id)"
send 200 "$COOKIE_USER" POST /api/rules '{"pattern":"0199000143","matchType":"exact","ttlPreset":"permanent"}'
send 200 "$COOKIE_USER" POST /api/proposals '{"pattern":"0199000144","matchType":"exact"}'
send 200 "$COOKIE_JAR" POST "/api/admin/events/${EVENT_ID}/reveal" '{}'

echo "[auth] export: own data only, no full number, hash or secret"
expect_status 401 /dev/null GET /api/account/export
expect_status 200 "$COOKIE_USER" GET /api/account/export
[[ "$(json j.profile.email)" == "$USER_EMAIL" ]]
[[ "$(json 'j.calls.length + " " + j.rules.personal.length + " " + j.rules.proposals.length')" == "1 1 1" ]]
[[ "$(json 'Object.keys(j.calls[0]).sort().join()')" == "action,occurredAt,prefix" ]]
if grep -qE "${ADMIN_EMAIL}|199000998|199000999|33199000142|password|token|[0-9a-f]{64}" "$BODY"; then
  echo "[auth] export holds data it should not"
  cat "$BODY"
  exit 1
fi

echo "[auth] public deletion page and account page"
expect_page /account-deletion 'Neo Matix Limited'
expect_page /compte 'Se connecter'
grep -qi '^cache-control: no-store' "$HEADERS"

echo "[auth] request mode is the default: no self-deletion, password checked"
expect_status 200 "$COOKIE_USER" GET /api/account
[[ "$(json j.deletionMode)" == "request" ]]
send 403 "$COOKIE_USER" POST /api/auth/delete-user "$PASSWORD_BODY"
send 403 "$COOKIE_USER" PUT /api/admin/deletion-mode '{"mode":"immediate"}'
expect_status 404 "$COOKIE_JAR" DELETE "/api/admin/deletion-requests/${USER_ID}"
send 400 "$COOKIE_USER" POST /api/account/deletion-request '{"password":"wrong-password"}'
send 400 "$COOKIE_USER" POST /api/account/deletion-request '{}'
send 200 "$COOKIE_USER" POST /api/account/deletion-request "$PASSWORD_BODY"
expect_status 200 "$COOKIE_USER" GET /api/account
[[ "$(json 'Boolean(j.deletionRequestedAt && j.deletionDeadline)')" == "true" ]]

echo "[auth] the admin cannot be deleted"
send 403 "$COOKIE_JAR" POST /api/account/deletion-request "$ADMIN_PASSWORD_BODY"
expect_status 404 "$COOKIE_JAR" DELETE "/api/admin/deletion-requests/${ADMIN_ID}"

echo "[auth] the admin processes the request: every user table is emptied"
expect_status 403 "$COOKIE_USER" DELETE "/api/admin/deletion-requests/${USER_ID}"
expect_status 200 "$COOKIE_JAR" GET /api/stats/instance
[[ "$(json j.pendingDeletions)" == "1" ]]
expect_status 200 "$COOKIE_JAR" GET /api/admin/deletion-requests
[[ "$(json 'j.requests.map(r => r.email).join()')" == "$USER_EMAIL" ]]
expect_status 200 "$COOKIE_JAR" DELETE "/api/admin/deletion-requests/${USER_ID}"
[[ "$(rows_of "$USER_ID" "$USER_EMAIL")" == "0" ]] || { echo "[auth] rows left after deletion"; exit 1; }
[[ "$(sql "select count(*) from number_reveals where event_id = '${EVENT_ID}'")" == "1" ]] \
  || { echo "[auth] the reveal record must be kept"; exit 1; }
expect_status 401 "$COOKIE_USER" GET /api/account

echo "[auth] immediate mode: the member deletes, with the password"
send 200 "$COOKIE_JAR" PUT /api/admin/deletion-mode '{"mode":"immediate"}'
send 403 "$COOKIE_JAR" POST /api/auth/delete-user "$ADMIN_PASSWORD_BODY"
NOW_EMAIL="now@example.com"
send 200 "$COOKIE_JAR" POST /api/invites "{\"email\":\"${NOW_EMAIL}\"}"
NOW_TOKEN="$(json j.token)"
: >"$COOKIE_USER"
send 200 "$COOKIE_USER" POST /api/auth/sign-up/email \
  "{\"name\":\"Now\",\"email\":\"${NOW_EMAIL}\",\"password\":\"${USER_PASSWORD}\",\"inviteToken\":\"${NOW_TOKEN}\"}"
expect_status 200 "$COOKIE_USER" GET /api/me
NOW_ID="$(json j.user.id)"
send 200 "$COOKIE_USER" POST /api/events '{"number":"0199000145","action":"allowed"}'
send 409 "$COOKIE_USER" POST /api/account/deletion-request "$PASSWORD_BODY"
send 403 "$COOKIE_USER" POST /api/auth/delete-user '{}'
send 400 "$COOKIE_USER" POST /api/auth/delete-user '{"password":"wrong-password"}'
send 200 "$COOKIE_USER" POST /api/auth/delete-user "$PASSWORD_BODY"
[[ "$(rows_of "$NOW_ID" "$NOW_EMAIL")" == "0" ]] || { echo "[auth] rows left after deletion"; exit 1; }
[[ "$(sql "select count(*) from auth.users")" == "1" ]]

echo "[auth] done"
