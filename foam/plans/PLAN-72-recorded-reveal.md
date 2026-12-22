# PLAN-72 — Recorded reveal (server)

- **Status**: verify
- **PRD**: [[../prd/PRD-72-shared-list-proposal-and-recorded-reveal|PRD-72]]
- **GitHub**: [#72](https://github.com/chatondearu/nomorecallcenter/issues/72)
- **Date**: 2026-12-22

## Summary

The reveal endpoint writes one record per reveal, in the same transaction as the read, and fails closed. The admin feed exposes the latest reveal of each event. Records are purged after 12 months.

The five answers of PRD-72's "Decisions settled here" table were confirmed by the maintainer on 2026-12-22; this plan implements them.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../decisions/ADR-011-admin-reveal-is-recorded\|ADR-011]] | Every reveal is recorded: which admin, which event, when |
| [[../decisions/ADR-010-caller-number-storage\|ADR-010]] | Reveal is one admin, one event, one number; members cannot reveal; no bulk reveal; reads expose prefix / hash only |
| [[../decisions/ADR-005-auth-model\|ADR-005]] | Admin session required |
| [[../decisions/ADR-004-backend-stack\|ADR-004]] | Drizzle schema and migrations in `@nmcc/db`, Nitro handlers in `@nmcc/app` |

Do not violate accepted ADRs without superseding them.

## Scope

### In scope

- `modules/db/src/schema/` (new `reveals.ts`, export in `index.ts`), one migration under `modules/db/drizzle/migrations/`
- `modules/app/server/api/admin/events/[id]/reveal.post.ts`, `feed.get.ts`, `server/utils/events-retention.ts`
- `scripts/stats-acceptance.sh`, `doc/api.md`, ADR-011 amendment

### Out of scope

- `modules/admin/**` (the dialog and the row mark are #82)
- Notifying the member, a reveal log page, a typed reason

## Technical approach

1. **Schema** `number_reveals`: `id` uuid pk; `admin_user_id` uuid → `users.id` (`on delete set null`, so the trace survives the admin account); `event_id` uuid, no foreign key (the event is purged at 90 days, the record stays 12 months); `member_user_id` uuid → `users.id` (`on delete set null`); `prefix` text nullable; `revealed_at` timestamptz default now. Indexes on `event_id` and `revealed_at`. No clear number, no hash.
2. **Endpoint**: inside `db.transaction`: select the event (`callerNumber`, `userId`, `prefix`), 404 if absent, insert the record, return `{ number }`. Any throw rolls back and yields a 500 with no number. Validation and `requireAdminSession` stay before the transaction.
3. **Feed**: left join the latest `number_reveals` row per event with the admin's e-mail; each event gains `reveal: { at, by } | null`. Keep the existing fields.
4. **Purge**: `purgeExpiredReveals(now)` deleting `revealed_at < now - 365 days`, called next to `purgeExpiredEvents` in the feed handler. A constant, no new environment variable.
5. **Docs**: `doc/api.md` (reveal is recorded, feed field, retention); ADR-011 "Amendments" with the five settled points.

## Tasks

- [x] Schema + `pnpm db:generate` migration (`0006_whole_pet_avengers.sql`)
- [x] Transactional reveal with the record; fail closed
- [x] Feed `reveal` field
- [x] 12-month purge
- [x] `stats-acceptance.sh`: reveal writes a row, feed shows it, a member gets 403 and writes none; also the purge and the fail-closed case
- [x] `doc/api.md`, ADR-011 amendment

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| Another issue adds a migration at the same time | #81 was designed without a schema change; if `main` gained a migration, rebase and regenerate rather than hand-merge the journal |
| The join slows the 5 s poll | Feed is capped at 200 rows; index on `event_id` |

## Test plan

- [x] Unit (`@nmcc/db` vitest): the retention cutoff helper for reveals
- [ ] Acceptance: the three cases above against a real Postgres (`pnpm smoke` first) — scripted in `stats-acceptance.sh`, not run yet
- [ ] Fail-closed: with the table renamed in a throwaway database, the endpoint answers an error and the body holds no `number` — scripted in `stats-acceptance.sh`, not run yet

## Verification

- [x] `pnpm install`, `pnpm smoke`, `pnpm test`, `pnpm typecheck` (2026-12-22, after rebase on `main`)
- [ ] `pnpm stats:acceptance` — not run: the command was not in the worker allowlist; to run before merge
- [x] ADR-011 amended with the five confirmed answers
