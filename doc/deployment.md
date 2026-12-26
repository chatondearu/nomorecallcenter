# Deployment

**Contributors:** day-to-day local setup (ports, `.env`, admin dev, Android) is in
[local-development.md](local-development.md). This page focuses on operator smoke and
OCI.

Self-host path for operators (ADR-008): **OCI + docker compose** for the API;
admin is a separate Nuxt app run next to the API (not a second compose service
in MVP). Android: GitHub Releases / F-Droid — see [`android/README.md`](../android/README.md).

## Full self-host smoke

End-to-end from empty machine to a screening-capable client:

```bash
# 1. Clone and install (host tools for migrate/seed), then set the secrets
pnpm install
cp .env.example .env   # change POSTGRES_PASSWORD, BETTER_AUTH_SECRET, NUMBER_HASH_SECRET

# 2. Postgres + API (local OCI build tagged nmcc-api by default)
# Exposed instance: first set BOOTSTRAP_ADMIN_EMAIL in .env (see "Admin UI" below)
docker compose up -d --build
curl -fsS http://127.0.0.1:3000/api/health

# 3. Schema + default FR lists seed (ARCEP prefixes, CC BY-SA; see NOTICE)
DATABASE_URL=postgresql://nmcc:nmcc@localhost:5432/nmcc pnpm db:migrate
DATABASE_URL=postgresql://nmcc:nmcc@localhost:5432/nmcc pnpm lists:seed

# 4. Admin UI (moderation / stats) — separate process
pnpm dev:admin

# 5. Open http://localhost:3001 and create the administrator account
#    (the page shown while the instance has no account)

# 6. Invite a member: admin → “Membres et invitations”, send the link

# 7. Android: install APK, set Instance URL → API base, sign in, grant Call Screening
# Emulator → host API: http://10.0.2.2:3000
# Physical device → LAN IP of the host, e.g. http://192.168.1.10:3000
```

Bundled scripts (wipe volumes where noted):

```bash
pnpm smoke              # compose up → health → migrate
pnpm auth:acceptance    # admin → invite → second user → reject open signup
pnpm lists:acceptance   # ARCEP seed → GET /api/lists/sync
pnpm admin:acceptance   # propose → approve via admin UI path
```

Stop: `pnpm compose:down` (add `-v` to wipe Postgres). Change `POSTGRES_PASSWORD`,
`BETTER_AUTH_SECRET` and `NUMBER_HASH_SECRET` before any real deployment (see `.env.example`).

## Number hash secret

`NUMBER_HASH_SECRET` keys the caller-number hashes (HMAC-SHA-256). Generate it once
(`openssl rand -hex 32`) and keep it: after a change, older events no longer group with new
ones. There is no default in Compose: while it is unset, the API refuses events (phones keep
them queued, 200 at most), and the admin proposals and shared-list pages fail (`500`) as soon as
they hold a full-number pattern.

### Upgrading from a version without it

1. Add `NUMBER_HASH_SECRET` to `.env`.
2. `docker compose up -d --build` (or pull the new image). Until step 3 is done, event ingest
   fails; phones keep the events queued.
3. Run the migration with the **same** secret; it rewrites the stored hashes and can be run
   again:

   ```bash
   DATABASE_URL=postgresql://nmcc:…@localhost:5432/nmcc NUMBER_HASH_SECRET=… pnpm db:migrate
   ```

   With the `nmcc-migrate` image, pass `-e NUMBER_HASH_SECRET` next to `DATABASE_URL`.
4. Update the Android app. Earlier versions also report **outgoing** calls. Events already
   stored record no direction, so dialled numbers cannot be told apart from callers: they stay
   until retention deletes them (`EVENTS_RETENTION_DAYS`, 90 by default). The updated app
   drops the events still waiting in its queue.

## OCI images (API)

Dockerfile: `modules/app/Dockerfile` (build context = monorepo root).

Compose service `api` uses:

| Variable | Default | Role |
| -------- | ------- | ---- |
| `DOCKER_IMAGE_API` | `nmcc-api` | Image name/tag for the API container |

### Local build (default)

```bash
docker compose build api
# or
docker build -f modules/app/Dockerfile -t nmcc-api .
docker compose up -d
```

### Pull a pre-built image (GHCR)

CI workflow [`.github/workflows/oci.yml`](../.github/workflows/oci.yml)
pushes `ghcr.io/<owner>/nmcc-api`, `nmcc-admin` (UI, port 3001, `API_PROXY_TARGET` for `/api`) and
`nmcc-migrate` (one-shot: `DATABASE_URL` → applies drizzle migrations, exits) on `main`, tags `v*` / `api-v*`, and
`workflow_dispatch`.

```bash
# Example after packages are public (or you are logged in to GHCR)
export DOCKER_IMAGE_API=ghcr.io/<owner>/nmcc-api:main
docker pull "$DOCKER_IMAGE_API"
docker compose up -d   # do not pass --build if you want the pulled tag
```

Private packages: `echo $GITHUB_TOKEN | docker login ghcr.io -u USER --password-stdin`.

### Admin (not an OCI service in MVP compose)

`@nmcc/admin` stays a host/dev process for MVP:

```bash
pnpm --filter @nmcc/admin build
pnpm --filter @nmcc/admin preview   # or pnpm dev:admin
```

Set `ADMIN_URL` on the API when the admin origin is not `http://localhost:3001`.
Proxy: `API_PROXY_TARGET` (default `http://127.0.0.1:3000`). Shipping a second
admin image is deferred (PRD open question).

## Compose details

```bash
pnpm install
docker compose up -d --build
curl -fsS http://127.0.0.1:3000/api/health
DATABASE_URL=postgresql://nmcc:nmcc@localhost:5432/nmcc pnpm db:migrate
DATABASE_URL=postgresql://nmcc:nmcc@localhost:5432/nmcc pnpm lists:seed
```

Database backups include **clear caller numbers** on `call_events.caller_number` (ADR-010). Treat dumps as sensitive. Retention still deletes old events.

`pnpm lists:seed` writes the lists of
[`modules/db/data/arcep-lists.json`](../modules/db/data/arcep-lists.json) (`fr-npv`, automated
callers; `fr-premium-0892`, premium-rate numbers) and bumps `schema_meta.lists.revision`. It needs no
network. A new list starts switched on; a later run keeps the admin's choice. Attribution text lives
in [`NOTICE`](../NOTICE) and per-row `attribution` / `source_date`.

**After an upgrade:** run `pnpm lists:seed` once after `pnpm db:migrate`, so the instance holds the
current prefixes. Entries no longer in the file (the MAJNUM `0892` tranches of earlier versions) are
removed from phones at their next sync. Until the seed runs after the named-lists migration, only
those tranches are blocked on a synced phone, not the whole `0892` prefix.

The file is updated by hand when ARCEP amends its plan: edit it, raise `bundleRevision`, run
`pnpm lists:bundle` for the Android asset, then seed again.

Switching a list off fully applies only to phones on the new app: 0.3.0 ignores lists and keeps
blocking its bundled `0892` prefix (it still drops the synced entries of a switched-off list at its
next sync).

Services: Postgres 17 + API image from `modules/app/Dockerfile`. Ports and env
defaults match `.env.example`. Busy ports: `API_PORT=3017 POSTGRES_PORT=5437 …`.

## Admin UI

Local (API already up on port 3000):

```bash
pnpm dev:admin
# http://localhost:3001 — first visit creates the administrator account; then Modération → Approuver
```

While the instance has no account, the admin leads to `/setup`, and whoever signs up
first becomes the administrator. **On any exposed instance, set `BOOTSTRAP_ADMIN_EMAIL`**
on the API (`.env` with compose) before it starts, to reserve the first account for that
address ([configuration.md](configuration.md)).

Acceptance (alternate ports; wipes compose volumes): `pnpm admin:acceptance`.

## Account deletion

Members delete their account at `<instance>/compte` (the Android app opens it). The mode is set
in the admin, “Suppression de comptes”:

- **On request** (default): the member asks, you delete the account there. **No e-mail is
  sent**: check that page (the overview shows the count) and process each request within one
  month (GDPR Art. 12(3)).
- **Immediate**: the member deletes the account alone, with their password.

`/account-deletion` is the public page explaining both. A deleted account may remain in your
database backups and server logs for as long as you keep them: say how long to your members.

## Erasing an instance

The administrator account cannot be deleted: an instance has one, and without it the next
sign-up would take the role. To erase everything, remove the instance; this drops the database
and every account in it:

```bash
docker compose down -v
```

Delete your backups and logs as well.

## Privacy policy page

The API app serves a public policy at `/privacy` (French and English, no sign-in). The
Android “About” screen always links to the publisher’s copy,
`https://nmcc.neomatix.ltd/privacy` (also the Google Play policy URL), whatever the
connected instance.

The text names Neo Matix Limited as publisher of the app, with `contact@neomatix.ltd`
for questions about it, and as the operator of the `nmcc.neomatix.ltd` website (visitor
request logs). It offers no accounts to the public: as operator of your server you are the
controller of your members’ data, and they send their access and deletion requests to
you. Update the page when the app or server starts collecting something else.

## Terms of service page

The API app also serves `/terms` (French and English, no sign-in). The text is the
publisher’s: it names Neo Matix Limited and Irish law, and says that the operator of an
instance is responsible for it and its users and may set their own rules.

## Android client

See [`android/README.md`](../android/README.md) (debug/release APK/AAB, F-Droid notes).

1. Build APK (JDK 17 + Android SDK 36).
2. Install; set **Instance URL** to your API.
3. Sign in; sync; grant **Call Screening** — UI does not claim “protected” until the role is held (ADR-008).
