# Project memory

Map of Content (MOC). Start here before product or architecture decisions.

## How to use

1. **New feature** → `cda-prd` → `foam/prd/PRD-NNN-slug.md`, link ADRs.
2. **Implementation** → `cda-plan` → `foam/plans/PLAN-NNN-slug.md`.
3. **Technical choice** → `foam/decisions/ADR-NNN-slug.md`.
4. **Sync kanban** → `import-kanban.sh` refreshes [[features/shipped|shipped]] / [[features/backlog|backlog]].

## Product

- [[product/vision|Vision & positioning]]

## Features

- [[features/index|Feature catalog]]
- [[features/shipped|Shipped]]
- [[features/backlog|Backlog]]

## Prototypes

- Allow list and contacts (draft): [`prototypes/allowlist-contacts.html`](prototypes/allowlist-contacts.html) · [[prototypes/allowlist-contacts|design note]]

## Architecture

- _(Add topic notes under `foam/architecture/` and link ADRs here.)_

## Decisions (ADRs)

Index: [[decisions/index|All ADRs]]

- [[decisions/ADR-001-mvp-product-constraints|ADR-001]] — MVP product constraints (accepted)
- [[decisions/ADR-002-default-list-sources|ADR-002]] — Default FR list sources (accepted)
- [[decisions/ADR-003-android-client-stack|ADR-003]] — Android client stack (accepted)
- [[decisions/ADR-004-backend-stack|ADR-004]] — Backend stack BAJO-shaped (accepted)
- [[decisions/ADR-005-auth-model|ADR-005]] — Auth model MVP (accepted)
- [[decisions/ADR-006-mvp-stats-surface|ADR-006]] — MVP stats surface (accepted)
- [[decisions/ADR-007-block-ttl-model|ADR-007]] — Personal block TTL model (accepted)
- [[decisions/ADR-008-distribution-channels|ADR-008]] — Distribution channels MVP (accepted)
- [[decisions/ADR-009-design-system|ADR-009]] — Design system MD3 (accepted)
- [[decisions/ADR-010-caller-number-storage|ADR-010]] — Caller number storage and admin reveal (accepted)
- [[decisions/ADR-011-admin-reveal-is-recorded|ADR-011]] — Admin number reveal is recorded and shown as such (accepted)
- [[decisions/ADR-012-brand-identity|ADR-012]] — Brand identity and icon set (accepted)
- [[decisions/ADR-013-ui-parity-gate|ADR-013]] — UI parity gate between Android and web (accepted)
- [[decisions/ADR-014-incoming-calls-and-keyed-hash|ADR-014]] — Incoming calls only, keyed number hash (accepted)
- [[decisions/ADR-015-android-release-signing|ADR-015]] — Android release signing with a sops-encrypted key (accepted)
- [[decisions/ADR-016-named-block-lists|ADR-016]] — Named block lists and ARCEP NPV source (accepted)
- [[decisions/ADR-017-google-play-distribution|ADR-017]] — Google Play as a distribution channel (accepted)

## PRDs & plans

| PRD | Status |
| --- | ------ |
| [[prd/PRD-1-mvp-and-vision\|PRD-1]] MVP + vision | approved |
| [[plans/PLAN-1-mvp-and-vision\|PLAN-1]] MVP + vision | draft |
| [[plans/PLAN-2-local-dev-and-device-acceptance\|PLAN-2]] Local dev + device acceptance | in-progress |
| [[prd/PRD-28-android-allow-and-screening-modes\|PRD-28]] Allow rules + screening modes | approved |
| [[plans/PLAN-28-android-allow-and-screening-modes\|PLAN-28]] Allow rules + screening modes | draft |
| [[prd/PRD-31-md3-ui-pass\|PRD-31]] MD3 UI pass | approved |
| [[plans/PLAN-31-md3-ui-pass\|PLAN-31]] MD3 UI pass | draft |
| [[prd/PRD-41-rich-visual-pass\|PRD-41]] Rich visual pass | approved |
| [[plans/PLAN-42-shared-visual-kit\|PLAN-42]] Shared visual kit | draft |
| [[plans/PLAN-43-android-stitch-screens\|PLAN-43]] Android Stitch screens | draft |
| [[plans/PLAN-44-admin-stitch-shell\|PLAN-44]] Admin Stitch shell | draft |
| [[plans/PLAN-45-site-stitch-hero\|PLAN-45]] Public Stitch landing | draft |
| [[prd/PRD-69-design-tokens-and-web-kit\|PRD-69]] Design tokens and web kit | approved |
| [[archive/plans/PLAN-69-design-tokens\|PLAN-69]] Design tokens for web and Android | verify |
| [[archive/plans/PLAN-70-web-kit\|PLAN-70]] Web kit on Reka UI | verify |
| [[prd/PRD-71-brand-identity\|PRD-71]] Brand identity | approved |
| [[archive/plans/PLAN-71-brand-identity\|PLAN-71]] Brand identity | verify |
| [[prd/PRD-72-shared-list-proposal-and-recorded-reveal\|PRD-72]] Propose to the shared list, recorded reveal | approved |
| [[archive/plans/PLAN-72-recorded-reveal\|PLAN-72]] Recorded reveal (server) | draft |
| [[archive/plans/PLAN-78-android-propose-to-shared-list\|PLAN-78]] Android: propose to the shared list | draft |
| [[prd/PRD-73-public-site-and-invitation\|PRD-73]] Public site and invitation redemption | approved |
| [[archive/plans/PLAN-73-invitation-redemption\|PLAN-73]] Invitation redemption page (X-01) | draft |
| [[archive/plans/PLAN-74-public-landing\|PLAN-74]] Public landing | draft |
| [[prd/PRD-75-android-screens\|PRD-75]] Android screens | approved |
| [[archive/plans/PLAN-75-android-home-journal-settings\|PLAN-75]] Android: first run, home, journal, settings | in review |
| [[archive/plans/PLAN-76-android-rules\|PLAN-76]] Android: rules list and rule form | draft |
| [[archive/plans/PLAN-77-android-instance-and-stats\|PLAN-77]] Android: instance sign-in and statistics | in review |
| [[prd/PRD-79-admin-console\|PRD-79]] Admin console | approved |
| [[archive/plans/PLAN-79-admin-shell-login-overview\|PLAN-79]] Admin: shell, sign-in, overview | in review |
| [[plans/PLAN-80-admin-moderation-and-shared-list\|PLAN-80]] Admin: moderation, shared list | draft |
| [[archive/plans/PLAN-81-admin-members-and-invitations\|PLAN-81]] Admin: members and invitations | draft |
| [[archive/plans/PLAN-82-admin-events-and-reveal\|PLAN-82]] Admin: events and reveal | draft |
| [[prd/PRD-84-ui-parity-check\|PRD-84]] UI parity check between Android and web | approved |
| [[archive/plans/PLAN-84-ui-parity-check\|PLAN-84]] UI parity check (tokens, components, captures, CI) | in review |
| [[prd/PRD-85-first-run-admin-setup\|PRD-85]] First-run admin setup and account screens | approved |
| [[archive/plans/PLAN-85-first-run-setup-prototype\|PLAN-85]] Prototype: first-run admin setup | draft |
| [[archive/plans/PLAN-86-first-run-admin-setup\|PLAN-86]] First-run admin setup | in review |
| [[prd/PRD-132-block-lists\|PRD-132]] Default block lists | approved |
| [[archive/plans/PLAN-132-android-list-snapshots\|PLAN-132]] Android: separate list snapshots | draft |
| [[archive/plans/PLAN-133-named-block-lists\|PLAN-133]] Named lists with an admin switch | draft |
| [[plans/PLAN-134-arcep-npv-seed\|PLAN-134]] ARCEP NPV from one source | draft |
| [[prd/PRD-143-google-play-release\|PRD-143]] First Google Play release | approved |
| [[plans/PLAN-143-google-play-release\|PLAN-143]] First Google Play release | draft |
| [[prd/PRD-172-allow-and-contacts-modes\|PRD-172]] Allow numbers, two contacts modes | approved |
| [[plans/PLAN-172-allow-and-contacts-modes\|PLAN-172]] Allow numbers, two contacts modes | draft |

Design direction epic: [#68](https://github.com/chatondearu/nomorecallcenter/issues/68) (audit: [`design-audit/REPORT.md`](design-audit/REPORT.md)). Execution status: `foam/board/` cards `69-…` to `82-…` and `84-…` to `86-…`.

- PRD template: `foam/prd/template.md`
- Plan template: `foam/plans/template.md`

## Tags

`#product` `#architecture` `#deployment` `#data` `#auth` `#privacy`
