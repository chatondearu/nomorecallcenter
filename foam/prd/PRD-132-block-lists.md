# PRD-132 — Default block lists

- **Status**: approved
- **GitHub**: [#132](https://github.com/chatondearu/nomorecallcenter/issues/132), [#133](https://github.com/chatondearu/nomorecallcenter/issues/133), [#134](https://github.com/chatondearu/nomorecallcenter/issues/134)
- **Date**: 2026-12-23
- **Tags**: #product #data

## Problem

A phone joined to an instance can lose server entries or never receive them, the server knows no
ARCEP automated-caller prefix (NPV), and an admin cannot switch a set of numbers off.

## Goals

- [ ] Server entries reliably reach phones and stay there
- [ ] The instance and the bundle hold the same ARCEP prefixes, from one source
- [ ] The admin switches a named list on or off for everyone

## Non-goals

- Other countries, community lists
- Per-member list choice

## Users & scenarios

| Persona | Scenario |
| ------- | -------- |
| Member | Approved entries and ARCEP prefixes are blocked after a sync, and after restarts |
| Member without instance | The bundled ARCEP list still blocks |
| Instance admin | Sees each list's licence, attribution and source date; switches premium-rate numbers off |

## Requirements

### Functional

- [x] Separate bundle and server snapshots on the phone (#132)
- [ ] Named lists, admin switch and page; sync returns only active entries (#133)
- [ ] NPV and `0892` seeded from one file that also generates the bundle; `02688 02689 05987 05988 05989` included after the caller spelling check (#134)
- [ ] `0892` labelled premium-rate; new ARCEP lists enabled by default (#134)

### Non-functional

- [ ] No protection lost on upgrade, offline included
- [ ] Every list carries licence, attribution and source date (Licence Ouverte 2.0, CC BY-SA)

## Related project memory

- ADRs: [[../decisions/ADR-001-mvp-product-constraints|ADR-001]], [[../decisions/ADR-002-default-list-sources|ADR-002]], [[../decisions/ADR-016-named-block-lists|ADR-016]]

## Open questions

1. How does an overseas NPV caller arrive on the phone (`0…`, `+262`, `+590`, `+594`, `+596`)? First task of #134.

## Success metrics

- A list switched off stops blocking after one sync; switched on, blocks again.

## Implementation pointer

In order: [[../archive/plans/PLAN-132-android-list-snapshots|PLAN-132]] →
[[../archive/plans/PLAN-133-named-block-lists|PLAN-133]] → [[../plans/PLAN-134-arcep-npv-seed|PLAN-134]]
