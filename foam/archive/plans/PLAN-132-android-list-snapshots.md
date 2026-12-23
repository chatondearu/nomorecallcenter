# PLAN-132 — Android: separate bundle and server snapshots

- **Status**: in review
- **PRD**: [[../../prd/PRD-132-block-lists|PRD-132]]
- **GitHub**: [#132](https://github.com/chatondearu/nomorecallcenter/issues/132)
- **Date**: 2026-12-23

## Summary

The bundle and the server write one stored snapshot and one revision, so server entries are dropped
or never requested. Give each its own.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../../decisions/ADR-002-default-list-sources\|ADR-002]] | The bundle keeps working without an instance |
| [[../../decisions/ADR-016-named-block-lists\|ADR-016]] | Two snapshots, two revisions |

## Scope

### In scope

- Android storage, bootstrap and sync

### Out of scope

- Server changes, list names (#133), bundle content (#134)

## Technical approach

Screening and the rules screen read **both** snapshots (union). Superseding bundled lists by server
lists comes with #133, which adds the information it needs; until then nothing is removed.

## Tasks

- [x] Failing test first: bundled phone against a server at revision 2 loses the server entries after a restart; against a server above 3, an old entry (revision ≤ 3) never arrives
- [x] Two stored snapshots: the bundle (replaced only by a newer asset) and the server (own revision, `since=0` when none)
- [x] Screening, SMS filter, number test and rules screen see the union; the per-entry device toggle works on either snapshot
- [x] Upgrade: entries of the old single snapshot that are not bundle ids (`npv-*`, `sva-*`) become the server snapshot at revision 0, so they block offline until the full resync replaces them
- [x] A change of instance URL drops the server snapshot and its revision

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| Upgrade empties the list | Test the upgrade from a stored old snapshot |
| One pattern in both snapshots shows twice | The rules screen already groups spellings; test one row |

## Test plan

Seams: `SyncCoordinator`, bootstrap and `LocalRuleStore` against a fake HTTP instance (JVM).

- [ ] The two collision cases, upgrade, URL change, tombstone removal
- [ ] `cd android && ./gradlew :app:testDebugUnitTest :matcher:test :app:assembleDebug`

## Verification

- [ ] Commands above pass
