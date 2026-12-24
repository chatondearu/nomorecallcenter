# PLAN-133 — Named block lists with an admin switch

- **Status**: draft
- **PRD**: [[../../prd/PRD-132-block-lists|PRD-132]]
- **GitHub**: [#133](https://github.com/chatondearu/nomorecallcenter/issues/133) (blocked by #132)
- **Date**: 2026-12-23

## Summary

Entries belong to named lists the instance admin switches on or off for everyone; sync returns only
active entries.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../../decisions/ADR-001-mvp-product-constraints\|ADR-001]] | Only moderated proposals add member entries |
| [[../../decisions/ADR-009-design-system\|ADR-009]] | Kit components, role colours |
| [[../../decisions/ADR-013-ui-parity-gate\|ADR-013]] | The new admin screen is registered in the parity and design routes |
| [[../../decisions/ADR-016-named-block-lists\|ADR-016]] | Effective active = entry and list; the response names managed lists |

## Scope

### In scope

- Schema and migration, sync, proposals, seed, admin API and page, Android use of the managed lists

### Out of scope

- NPV data and the source file (#134), per-member choice, list names on the phone

## Technical approach

- `lists`: `slug`, name, licence, attribution, source date, `enabled` (default true). Entries get a
  required list; uniqueness becomes (list, pattern). Lists here: `proposals`, `fr-premium-0892`.
- Sync: `active` = entry active and list enabled; `since=0` returns only those. The response adds
  `lists` (slug, name, enabled) for lists holding at least one entry.
- A toggle locks the revision row first (as proposal writes do), bumps it once and stamps the list's
  entries; setting the current value changes nothing. Entries removed one by one stay removed.
- Android: each bundled entry carries its list slug; bundled entries of a managed list are ignored
  once a server snapshot exists. An older server sends no `lists`: the whole bundle stays.

## Tasks

- [ ] Migration: create both lists, attach existing entries by source, then require the list
- [ ] Seed and proposal upserts target (list, pattern); neither takes over the other's entry nor changes `enabled`
- [ ] Sync effective state and `lists`
- [ ] Admin-only API to list (with entry counts) and toggle
- [ ] Admin page "Listes" and nav item: licence, attribution, source date, switch, confirmation before switching off; keyboard accessible
- [ ] Moderation says so when `proposals` is off (an approval would not block)
- [ ] Android: list slug in the bundle (revision bumped) and superseding of managed lists
- [ ] `doc/api.md`; acceptance script and parity / design route registration

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| Migration on an instance with data | Acceptance run migrating existing seed and proposal rows |
| Managed list removes bundle coverage | Only lists with entries are named; a seed fixture holds `0892` |

## Test plan

Seams: the HTTP API (lists acceptance), the Android sync against a fake instance.

- [ ] Toggle off → `since=<rev>` returns tombstones and `since=0` omits them; on → back; individually removed entries stay off
- [ ] Member gets 403; seed after toggle-off keeps it off
- [ ] Android: switched-off list stops blocking, bundled twin included; old server keeps the bundle

## Verification

- [ ] `pnpm run test`, `pnpm run typecheck`, `pnpm build`, `pnpm lists:acceptance`, `pnpm rules:acceptance`, `pnpm admin:acceptance`
- [ ] `nix develop -c pnpm ui:parity`; Android tests and `:app:assembleDebug`
