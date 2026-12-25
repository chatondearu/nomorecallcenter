# API

Base URL defaults to `http://localhost:3000`. Session cookies come from Better Auth (`/api/auth/*`).

## Health

`GET /api/health` — public. Returns `{ ok: true, ... }` when the API is up.

## Setup

`GET /api/setup` — public, `Cache-Control: no-store`. Returns `{ "needsSetup": true }` while the instance has no account, `false` afterwards. The admin uses it to choose between `/setup` and `/login`.

## Auth (Better Auth)

- `POST /api/auth/sign-up/email` — first user becomes admin; later signups need `inviteToken`.
- `POST /api/auth/sign-in/email` — email/password session cookie.
- `GET /api/me` — authenticated; returns `{ user: { id, email, name, role } }`.
- `POST /api/invites` — admin only; create invite `{ email?, expiresInDays? }` → `{ invite, token, url }`. `url` is `<BETTER_AUTH_URL>/rejoindre?invitation=<token>`, the page where the invited person creates the account. `400` when `email` is not an address or the duration is out of range.
- `GET /api/invites/by-token/:token` — public (the token is the right to read). Valid invite → `{ email, expiresAt }`, `email` being `null` when the invite is not bound. Unknown, used and expired tokens all answer the same `404`.

## Account, export and deletion

Web pages: `/compte` (signed-in account: export and deletion; shows a sign-in form otherwise, `Cache-Control: no-store`) and `/account-deletion` (public, the web deletion URL given to Google Play).

The instance has one deletion mode, `request` (default, also when unset) or `immediate`, set by the admin and stored in `schema_meta.account_deletion_mode`.

| Method | Path | Who | Notes |
| ------ | ---- | --- | ----- |
| `GET` | `/api/account` | signed in | `{ email, role, deletionMode, deletionRequestedAt, deletionDeadline }`; the last two are `null` without a request. The deadline is one month after the request. `no-store` |
| `GET` | `/api/account/export` | signed in | JSON attachment `{ exportedAt, profile: { name, email, role, createdAt }, rules: { personal, proposals }, calls: [{ prefix, occurredAt, action }] }`, the caller's data only: no full number, hash, password or token. `no-store` |
| `POST` | `/api/account/deletion-request` | member | `{ password }`, `request` mode: `{ ok }`, the first request date is kept. `400` wrong password, `403` admin, `409` `immediate` mode |
| `POST` | `/api/auth/delete-user` | member | `{ password }`, `immediate` mode only: deletes the account. `403` without a password, in `request` mode, or for the admin; `400` wrong password |
| `GET` | `/api/admin/deletion-requests` | admin | `{ mode, requests: [{ id, email, requestedAt, deadline }] }`, oldest first. Requests stay listed after a mode change |
| `DELETE` | `/api/admin/deletion-requests/:id` | admin | deletes an account that has a pending request → `{ ok }`; `404` otherwise |
| `PUT` | `/api/admin/deletion-mode` | admin | `{ mode }` → `{ mode }`; `400` on another value |

Deletion removes the account, its sessions, call events, personal rules and proposals, its e-mail on invitations (unused invitations for the address are deleted) and its verification rows. Number reveal records and approved shared-list entries stay, without a user id. The admin account cannot be deleted.

A deleted account's session answers `401`; the Android app then signs out.

## Members and invitations (admin)

| Method | Path | Notes |
| ------ | ---- | ----- |
| `GET` | `/api/admin/members` | `{ members: [{ id, email, role, createdAt }] }`, oldest first |
| `GET` | `/api/invites` | `{ invites: [{ id, email, expiresAt, createdAt, state, usedByEmail, url }] }`, pending first, then latest expiry first. `state`: `pending` \| `used` \| `expired`. `url` is `null` unless `pending`; the token is not a separate field. Sent with `Cache-Control: no-store` |
| `DELETE` | `/api/invites/:id` | revoke: deletes an unused invitation, expired or not → `{ ok }`; `400` invalid id, `404` unknown, `409` already used |

Admin only (`403` for members).

## Lists sync

`GET /api/lists/sync?since=<n>` — **authenticated** (member or admin).

| Query | Meaning |
| ----- | ------- |
| `since` | Non-negative integer. Default `0`. |

**Contract**

- `since=0`: full snapshot of **active** shared list entries.
- `since>0`: entries with `revision > since`, including **inactive** tombstones (`active: false`).
- An entry is active only when the entry is **and** its named list is enabled (ADR-016).
- `lists`: the lists the server manages, on or off (those holding at least one entry, removed ones included). The Android app drops its bundled entries of those lists; a server that sends no `lists` leaves the whole bundle in place.

Response:

```json
{
  "revision": 3,
  "since": 0,
  "lists": [{ "slug": "fr-premium-0892", "name": "Numéros surtaxés 0892", "enabled": true }],
  "entries": [
    {
      "id": "uuid",
      "pattern": "0892",
      "source": "arcep-numbering-plan",
      "attribution": "Premium-rate range of the ARCEP French numbering plan …",
      "sourceDate": "2026-10-16",
      "active": true,
      "revision": 3
    }
  ]
}
```

Unauthenticated callers receive `401`.

## Personal rules (TTL)

Authenticated member/admin. Server stores `expiresAt` (null = permanent). Presets: `1h` | `24h` | `7d` | `30d` | `permanent`. Match types: `exact` | `prefix`.

| Method | Path | Body / notes |
| ------ | ---- | ------------ |
| `POST` | `/api/rules` | `{ pattern, matchType, ttlPreset, effect? }` → `{ rule }`. `effect` is `allow` or `block` (default `block`). The same pattern may exist once per effect. |
| `GET` | `/api/rules/sync` | Active rules only (expired omitted) → `{ rules: [...] }` |
| `POST` | `/api/rules/:id/renew` | optional `{ ttlPreset }` — restart TTL from now |
| `POST` | `/api/rules/:id/make-permanent` | sets `ttlPreset=permanent`, `expiresAt=null` |
| `DELETE` | `/api/rules/:id` | owner only |

Rule object: `{ id, pattern, matchType, effect, ttlPreset, expiresAt, active, createdAt, updatedAt }`.

Allow rules are personal only. `POST /api/proposals` with an allow rule returns `400` (shared lists stay block-only).

## Proposals (moderated)

Proposing never mutates the shared list until an admin approves (ADR-007).

| Method | Path | Who | Notes |
| ------ | ---- | --- | ----- |
| `POST` | `/api/proposals` | member | `{ personalRuleId }` **or** `{ pattern, matchType }` → pending proposal |
| `GET` | `/api/proposals?status=pending` | admin | `status`: `pending` (default) \| `approved` \| `rejected` \| `all` |
| `POST` | `/api/proposals/:id/approve` | admin | upserts `list_entries`, bumps list revision |
| `POST` | `/api/proposals/:id/reject` | admin | closes proposal; list unchanged |
| `POST` | `/api/proposals/:id/reopen` | admin | undo: `approved` or `rejected` → `pending`; `409` when already pending |

Members receive `403` on approve/reject/reopen/list.

`GET /api/proposals` returns `{ memberCount, proposals }`. Besides the stored fields, each proposal has `proposedByEmail`, `reviewedByEmail`, `fullNumber`, `listed` (the pattern is on the shared list from a proposal), and for pending ones `proposerCount` (distinct members pending on the same pattern), `matchingCalls30d` and `matchingCallsExact`.

**One pattern, several spellings**: `0…`, `33…` and `0033…` are the same pattern (as on the phone) for `proposerCount`, `listed`, reopen, the shared list and removal. Removing one tombstones every spelling.

**Call counts** come from the event prefix (8 digits at most), and from the number hash for a full number; no clear number is read. `matchingCalls30d` is `null` when nothing certain matched and some events cannot be told apart; `matchingCallsExact: false` with a number means "at least".

**Reopen** of an approval deactivates the shared entry (tombstone, new revision) unless another approval of the same pattern still holds it. The response is `{ proposal, listRevision }`, `listRevision` being `null` when the list did not change. A pattern is unique per named list: approving one that is also an ARCEP entry adds a second entry in the `proposals` list, and undoing it leaves the ARCEP one.

`GET /api/proposals` and `GET /api/admin/list-entries` also return `listEnabled`: `false` when the `proposals` list is switched off (an approval is stored but does not block).

## Shared list (admin)

| Method | Path | Notes |
| ------ | ---- | ----- |
| `GET` | `/api/admin/list-entries` | `{ memberCount, entries }`: active entries that came from proposals, with `id`, `pattern`, `matchType`, `fullNumber`, `addedAt`, `approvedByEmail`, `proposedByEmail`, `blockedCalls30d`, `blockedCallsExact` |
| `DELETE` | `/api/admin/list-entries/:id` | tombstone + new revision → `{ ok, listRevision }`; `404` unknown, `409` when not an active proposal entry |

Admin only (`403` for members). The proposals keep their `approved` status.

## Named lists (admin)

Every shared entry belongs to one list: `proposals` (approved member proposals), `fr-npv` (ARCEP automated-caller prefixes) or `fr-premium-0892` (premium-rate numbers); the last two come from the seed. The switch applies to every member; there is no per-member choice.

| Method | Path | Notes |
| ------ | ---- | ----- |
| `GET` | `/api/admin/lists` | `{ memberCount, lists }`: each with `slug`, `name`, `licence`, `attribution`, `sourceDate`, `enabled`, `entryCount` (active entries) |
| `PATCH` | `/api/admin/lists/:slug` | `{ enabled }` → `{ ok, enabled, listRevision }`, `listRevision` being `null` when the list already had that value; `400` not a boolean, `404` unknown list |

Admin only (`403` for members). A switch bumps the list revision once; entries removed one by one stay removed. A seed run never changes `enabled`.

## Call events + stats

Privacy (ADR-010): ingest may store the **clear normalized number** (`number`). Only the admin feed returns `hash` (ADR-014: HMAC-SHA-256 with `NUMBER_HASH_SECRET`); ingest and stats responses carry no hash. No route except the reveal returns the clear number. The prefix is not anonymity, and an admin can post guessed numbers and compare them in the feed. The Android app reports incoming calls and blocked SMS, not outgoing calls. An instance admin reveals one event with `POST /api/admin/events/:id/reveal`; every reveal is recorded (ADR-011). Prefix stays 2–8 digits. Retention via `EVENTS_RETENTION_DAYS` (default `90`) deletes the row, clear number included. Old rows without a stored number reveal as `""`.

### Ingest

`POST /api/events` — authenticated.

Body:

```json
{
  "prefix": "0892",
  "number": "0612345678",
  "hash": "<64-char sha256 hex>",
  "action": "blocked",
  "occurredAt": "2026-10-14T12:00:00.000Z"
}
```

- At least one of `prefix`, `hash` (alias `numberHash`), or `number` is required.
- `number`: clear caller (2–15 digits). Stored normalized (FR national `0…` → `33…`). The display hash is `HMAC-SHA-256(NUMBER_HASH_SECRET, SHA-256 hex of those digits)` and replaces a client-supplied hash.
- `hash`: SHA-256 hex, used only without `number`; it is keyed the same way before storage.
- `action`: `screened` | `blocked` | `allowed`.
- `occurredAt` optional (defaults to server now).
- Fields `phone` and `fullNumber` → `400`. A prefix longer than 8 digits → `400`.

Response: `{ event: { id, prefix, action, occurredAt, userId } }` — no clear number, no hash.

### Admin reveal

`POST /api/admin/events/:id/reveal` — **admin only** (`403` for members).

Returns `{ number }` for that one event. `number` is `""` when the row has no stored clear value. Not a list endpoint.

Every reveal is recorded (ADR-011). The read and the record run in one transaction: a `number_reveals` row holds the admin user id, the event id, the member user id, the event prefix and the time. It never holds the clear number or its hash.

- **Fail closed**: when the record cannot be written, the endpoint answers `500` and no number.
- `400` (invalid id), `403` (member) and `404` (unknown event) write no record.
- **Retention**: records are kept 12 months (fixed, no environment variable), longer than the events they refer to, then purged lazily when the admin feed is read.
- **Readers**: instance admins only, through the `reveal` field of the admin feed. There is no member endpoint and the member is not notified.

### Personal stats

`GET /api/stats/me` — authenticated.

```json
{
  "scope": "personal",
  "retentionCutoff": "...",
  "counters": {
    "7d": { "screened": 0, "blocked": 1, "allowed": 0 },
    "30d": { "screened": 0, "blocked": 1, "allowed": 0 }
  },
  "topPrefixes": [{ "prefix": "0892", "count": 1 }],
  "recent": [{ "id": "...", "prefix": "0892", "action": "blocked", "occurredAt": "..." }]
}
```

### Instance stats

`GET /api/stats/instance` — authenticated (member or admin).

Same shape as personal with `scope: "instance"` and aggregates across users. Recent items omit `userId` for members.

Admin extras on the same response:

```json
{
  "proposalFunnel": { "submitted": 3, "pending": 1, "approved": 1, "rejected": 1 },
  "eventVolume": 42,
  "pendingDeletions": 0
}
```

`submitted` = pending + approved + rejected.

### Admin live feed (poll)

`GET /api/admin/events/feed?limit=50` — **admin only** (`403` for members).

Returns `{ retentionCutoff, events: [{ id, prefix, hash, action, userId, memberEmail, occurredAt, reveal }] }` ordered newest-first (max `limit` 200).

Optional filters, applied before `limit`: `action` (`screened` | `blocked` | `allowed`) and `userId` (member id, uuid). Any other value answers `400`.

`reveal` is `null` when the event was never revealed, else the latest reveal: `{ "at": "<ISO date>", "by": "<admin e-mail>" }`. `by` is `null` when the admin account no longer exists.
