# ADR-016 — Named block lists and ARCEP NPV source

- **Status**: accepted
- **Date**: 2026-12-23
- **Tags**: #data #license #architecture
- **Amends**: [[ADR-002-default-list-sources|ADR-002]] (which stays accepted)

## Context

The shared list is one flat table. The server seeds only `0892` (from MAJNUM) and has no ARCEP
automated-caller prefix (NPV); those exist only in a hand-written Android bundle. Bundle and server
also share one revision counter on the phone ([#132](https://github.com/chatondearu/nomorecallcenter/issues/132)).
The maintainer approved named lists that the instance admin switches on or off for everyone.

## Decision

1. **Named lists**: every shared entry belongs to one list with a name, licence, attribution, source
   date and an instance-wide on/off switch. A sync entry is active only when the entry is active and
   its list is enabled. No per-member choice.
2. **ARCEP lists are enabled by default**, new ones included. A seed run never changes the switch.
3. **NPV source**: besides the open data of ADR-002, prefixes may be copied by hand from the ARCEP
   numbering plan (decision 2018-0881 as amended, ARCEP numbering page), with source URL and date.
   One file in the repository feeds both the server seed and the Android bundle.
4. **`0892` is a premium-rate range**, not a telemarketing one. It is its own list, seeded as the
   whole prefix from the same file; the MAJNUM download is dropped.
5. **On the phone**, bundle and server snapshots are separate, each with its own revision. The sync
   response names the lists the server manages (lists holding at least one entry, on or off). The
   server snapshot replaces the bundled entries of those lists; other bundled entries stay. A server
   that names none leaves the whole bundle in place.

## Alternatives considered

| Alternative | Why rejected |
| ----------- | ------------ |
| Server snapshot replaces the whole bundle | An instance not yet seeded would remove the NPV protection |
| Always add bundle and server together | The admin could not switch a bundled list off |
| Keep MAJNUM `0892` tranches on the server | The bundle could not be generated from the same source |
| Vendor a community list | No data licence found that fits CC BY-SA (ADR-002) |

## Consequences

- **Positive**: one auditable source; the admin's switch holds on phones.
- **Negative**: the file is refreshed by hand when ARCEP amends the plan.
- **Not verified**: the reuse terms of the ARCEP numbering page (the prefixes are regulatory facts);
  how overseas NPV callers are spelled on the phone.
- **Constraint**: a phone that has not synced keeps its bundle, whatever the admin chose.

## References

- [[../prd/PRD-132-block-lists|PRD-132]]
- https://www.arcep.fr/la-regulation/grands-dossiers-thematiques-transverses/la-numerotation.html
- Issues #132, #133, #134
