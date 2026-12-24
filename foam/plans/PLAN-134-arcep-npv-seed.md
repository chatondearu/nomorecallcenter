# PLAN-134 — ARCEP NPV prefixes from one source

- **Status**: draft
- **PRD**: [[../prd/PRD-132-block-lists|PRD-132]]
- **GitHub**: [#134](https://github.com/chatondearu/nomorecallcenter/issues/134) (blocked by #132, #133)
- **Date**: 2026-12-23

## Summary

One source file feeds the server seed and the Android bundle: NPV prefixes plus the `0892`
premium-rate list.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../decisions/ADR-002-default-list-sources\|ADR-002]] | ARCEP-derived only, attribution and date, CC BY-SA |
| [[../decisions/ADR-016-named-block-lists\|ADR-016]] | One file; `0892` premium-rate; new ARCEP lists enabled |

## Scope

### In scope

- Source file, seed, bundle generator, `0892` wording, notices and docs

### Out of scope

- Other countries, community lists

## Technical approach

The file holds, per list: slug (`fr-npv`, `fr-premium-0892`), name, licence, attribution, source URL
and date, prefixes in national spelling (the matcher already maps `0…` to `33…`). It also holds the
bundle revision. The seed reads it, so no network access is needed.

NPV: `0162 0163 02688 02689 0270 0271 0377 0378 0424 0425 0568 0569 05987 05988 05989 09475-09479 0948 0949`.

## Tasks

- [ ] **First:** verify how overseas NPV callers are spelled, from the ARCEP text or a real call (`0…`, `+262`, `+590`, `+594`, `+596`), and record the result here. Add `02688 02689 05987 05988 05989` only then, with the extra spellings if needed. The other tasks do not wait for it
- [x] Source file (`modules/db/data/arcep-lists.json`)
- [ ] Re-check the prefixes and the source date on the ARCEP page. Not done (2026-12-24): the worker was denied access to `arcep.fr`. The prefixes are the ones listed above; the source date in the file (2026-10-16) is the day they were first copied into the repository
- [x] Seed from the file: lists and entries, stale ARCEP entries (MAJNUM `0892…` tranches) tombstoned, switches untouched; remove the MAJNUM download, parser, its test and env variable
- [x] Generate the Android bundle from the file (revision bumped, one spelling per prefix); a test fails when the committed bundle is stale
- [x] `0892` as premium-rate everywhere it is described; `NOTICE`, operator docs (run `lists:seed` after upgrade), lists acceptance

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| Overseas spelling stays unverified | Ship without the five and say so; #134 stays open |
| NPV also covers wanted automated calls (deliveries, reminders) | The admin switch and personal allow rules |
| Instance not reseeded | Phones keep the bundled NPV (ADR-016) |

## Test plan

Seams: the seed against a database (lists acceptance), the generator output, the matcher.
`modules/db/src/arcep-majnum.test.ts` is deleted with the parser it tests (see Tasks).

- [ ] Seed twice: same active set; both lists enabled; a disabled list stays disabled
- [ ] A number of each prefix is blocked in national and `33` spelling; `0269…` and `0590…` outside the ranges are not

## Verification

- [ ] `pnpm run test`, `pnpm run typecheck`, `pnpm lists:acceptance`
- [ ] `cd android && ./gradlew :matcher:test :app:testDebugUnitTest :app:assembleDebug`
