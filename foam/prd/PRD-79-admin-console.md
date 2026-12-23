# PRD-79 — Admin console

- **Status**: approved
- **GitHub**: [#79](https://github.com/chatondearu/nomorecallcenter/issues/79) (shell, sign-in, overview), [#80](https://github.com/chatondearu/nomorecallcenter/issues/80) (moderation, shared list), [#81](https://github.com/chatondearu/nomorecallcenter/issues/81) (members, invitations), [#82](https://github.com/chatondearu/nomorecallcenter/issues/82) (events, reveal) · epic [#68](https://github.com/chatondearu/nomorecallcenter/issues/68)
- **Date**: 2026-12-22
- **Tags**: #product #design #admin

## Problem

The audit rated one Blocker, three High and five Medium findings on the admin ([`REPORT.md`](../design-audit/REPORT.md), ADM-01 to ADM-14):

- **ADM-01** (Blocker): primary button labels are unreadable. Fixed in the kit by #69; the admin pages adopt the new components here.
- **ADM-02**: approving a proposal is one click, applies to every member's phone, has no undo, and no page can remove a shared entry.
- **ADM-03**: the moderator sees a pattern, a raw enum and a date, nothing else.
- **ADM-04**: "Membres" lists no member and loses the invitation when the page is left.
- **ADM-06**: "Révéler" sits on a list that moves every five seconds, names no event, and does not say whether it is recorded.

The maintainer validated six prototype pages, one of them a new screen (shared list).

## Goals

- [ ] An admin can read every control and every state, in light and dark, at 1440 and on a phone.
- [ ] A moderation decision is informed and reversible.
- [ ] Members and invitations are visible and manageable.
- [ ] A reveal is deliberate, named, and declared as recorded.

## Non-goals

- Roles beyond admin and member, removing or suspending a member, changing a role.
- Editing the ARCEP list, adding a shared entry without a proposal.
- A reveal log page, export, or audit trail UI beyond the events row.
- Real-time transport (polling stays), pagination beyond what the feed has.
- The token and kit work (PRD-69), the reveal record itself (PRD-72, #72), the `/rejoindre` page (PRD-73, #73), the first-run setup page (PRD-85, #86).

## Breakdown and why it differs from the hand-off

The hand-off listed "admin" as one item. The pages are independent files, but three of them need API endpoints that do not exist, which makes one issue too large. Four issues: the frame first, then three pages in parallel, each a vertical slice (endpoint + page).

| Issue | Pages (prototype) | Findings | API work | Blocked by |
| ----- | ----------------- | -------- | -------- | ---------- |
| [#79](https://github.com/chatondearu/nomorecallcenter/issues/79) | shell, `01-login`, `02-overview` | ADM-08, 10, 12, 13 | none | #70, #71, #84 |
| [#80](https://github.com/chatondearu/nomorecallcenter/issues/80) | `03-moderation`, `06-shared-list` | ADM-02, 03, 09, 11, 14 | evidence fields, undo, shared-list read and remove | #79 |
| [#81](https://github.com/chatondearu/nomorecallcenter/issues/81) | `04-members` | ADM-04, X-01 (admin part), ADM-09 | members list, invitations list, revoke | #79, #73 |
| [#82](https://github.com/chatondearu/nomorecallcenter/issues/82) | `05-events` | ADM-06, 07, 09, 14 | member e-mail and filters on the feed | #79, #72 |

**Maintainer decisions, 2026-12-22** (relayed by the orchestrator):

- Admin slices merge only when the UI parity check passes ([[PRD-84-ui-parity-check|PRD-84]]). #79 is blocked by #84, and #80 to #82 through it. Each slice registers its routes in `design/parity.json` and runs `pnpm ui:parity`.
- The first administrator account gets a page ([[PRD-85-first-run-admin-setup|PRD-85]]). #86 adds `/setup` and the redirect from `/login` on an instance without an account, on top of the auth layout and the middleware #79 leaves. #79 itself does not build it.

Path ownership after #79: #80 owns `pages/proposals.vue`, a new shared-list page, `server/api/proposals/**` and the list admin endpoints; #81 owns `pages/invites.vue`, `server/api/invites/**` (list, revoke) and the members endpoint; #82 owns `pages/events.vue` and `server/api/admin/events/feed.get.ts`. Only #80 touches `layouts/default.vue` again (one nav item). Each appends its own section to `doc/api.md`.

What the code says about the API (all checked):

- `GET /api/proposals` returns `proposedBy` as a user id and no evidence (`server/api/proposals/index.get.ts`).
- Approve upserts a `list_entries` row and bumps the revision (`server/utils/list-revision.ts`); nothing reverses it. `GET /api/lists/sync` already sends inactive tombstones for `since > 0`, so a removal reaches phones without a client change.
- `list_entries` has no match type and no link to its proposal; both are found by joining `proposals` on `pattern`.
- Invitations can only be created (`server/api/invites/index.post.ts`); there is no list, no revoke, and no members endpoint.
- The feed returns `userId`, not an e-mail, and takes only `limit` (`server/api/admin/events/feed.get.ts`).

## Users & scenarios

| Persona | Scenario |
| ------- | -------- |
| Instance admin | Opens the overview: "3 propositions en attente · Examiner" is the first thing on the page. |
| Moderator | Sees that `+33 6` was proposed by one member, matches 2 calls and covers a hundred million numbers; the approve dialog warns; they reject. |
| Moderator | Approves `+33 1 62 …` by mistake, taps "Annuler" on the toast. A week later, removes another pattern from "Liste partagée". |
| Instance admin | Creates an invitation, copies the link, comes back the next day and copies it again from the table; revokes one sent to the wrong person. |
| Instance admin | Filters events to "Bloqués" for one member, reveals one number after reading that the reveal is recorded, hides it again. |
| Admin on a phone | Uses the menu and every action with 44 px targets. |

## Requirements

### Functional — #79 shell, sign-in, overview

- [ ] Shell: logo, kit `NavItem`s (Vue d'ensemble, Modération, Membres et invitations, Événements), "Se déconnecter", mobile menu, skip link, per-page titles, French `error.vue`.
- [ ] Sign-in on kit `Field` and `Button`: idle, busy, error on the field, `?error=admin`.
- [ ] Overview: queue card, "Appels" table (Analysés, Bloqués, Autorisés × 7 j, 30 j), last update time, stale banner on a failed poll, fresh-instance empty state.
- [ ] One composable turns an API failure into a French sentence per status code and keeps the server text for the console.

### Functional — #80 moderation, shared list

- [ ] Queue with evidence, approve dialog with reach and short-prefix warning, one-click reject, undo toast for both, "En attente / Traitées" tabs, polling, empty state.
- [ ] Shared list page: entries that came from proposals (pattern, match type in words and coverage, added on, approved by, proposed by, calls blocked over 30 days), remove behind a dialog, a line saying the Liste ARCEP is not edited here.
- [ ] API: enriched proposals list; undo endpoint (back to `pending`; an undone approval deactivates its list entry and bumps the revision); shared-list read and remove (tombstone + revision).

### Functional — #81 members, invitations

- [ ] Members table (e-mail, role, joined), invitations table (recipient, expiry, state: En attente, Utilisée, Expirée; "Copier le lien", "Révoquer" behind a dialog), creation form stating that no e-mail is sent, created panel with the link in a `CopyField` and its expiry.
- [ ] API: members list, invitations list (link only for a pending one), revoke of an unused invitation by deleting it.

### Functional — #82 events, reveal

- [ ] Table (Heure, Membre, Préfixe, Statut pill, Empreinte, action), new-events banner, filters by status and member with count and clear.
- [ ] Reveal dialog naming member, time and prefix and stating "consigné" (ADR-011 decision 2); revealed row with the number, "Révélé · consigné", "Masquer"; an event revealed earlier says by whom and when (ADR-011 decision 3, feed field of #72).
- [ ] API: feed returns the member e-mail and accepts `action` and `userId` filters.

### Non-functional

- [ ] Kit components only; `system-*` and status roles only; no `window.confirm`; no static palette class.
- [ ] Every new endpoint requires an admin session (`requireAdminSession`) and is covered by an acceptance script.
- [ ] 1440 and 375, light and dark, no horizontal overflow; 44 px minimum targets below `md`.
- [ ] French copy, glossary terms; dates local and short ("20 déc. 2026", "14:02").
- [ ] Polling stays announced in a polite live region; dialogs trap focus and return it (Reka UI).

## Related project memory

- ADRs: [[../decisions/ADR-009-design-system|ADR-009]], [[../decisions/ADR-010-caller-number-storage|ADR-010]], [[../decisions/ADR-011-admin-reveal-is-recorded|ADR-011]], [[../decisions/ADR-005-auth-model|ADR-005]], [[../decisions/ADR-006-mvp-stats-surface|ADR-006]], [[../decisions/ADR-001-mvp-product-constraints|ADR-001]], [[../decisions/ADR-002-default-list-sources|ADR-002]]
- Audit: [`REPORT.md`](../design-audit/REPORT.md) ADM-01 to ADM-14, X-03, X-04, X-06, part 3.2 web
- Prototypes: [`design/prototypes/admin/`](../../design/prototypes/admin/) pages 01 to 06
- Depends on: [[PRD-69-design-tokens-and-web-kit|PRD-69]], [[PRD-71-brand-identity|PRD-71]], [[PRD-72-shared-list-proposal-and-recorded-reveal|PRD-72]], [[PRD-73-public-site-and-invitation|PRD-73]]

## Open questions

1. "Calls matching the pattern over 30 days" (ADM-03) and "calls blocked over 30 days" (shared list) are counted from `call_events.prefix`, which holds 2 to 8 digits. A pattern longer than the stored prefix cannot be counted exactly; #80 then shows the count for the stored prefix and says "au moins" or hides the figure. The worker picks the one the data supports and states it in the PR.
2. Undo has no time limit on the server (the toast does); the "Traitées" tab does not offer undo in the prototype. Kept that way.

## Success metrics

- No `window.confirm` and no raw `statusMessage` left in `modules/admin`.
- An approval can be reversed from the toast, and later from "Liste partagée".
- An invitation created yesterday can still be copied today.
- Every reveal shown in the UI has a row in `number_reveals`.

## Implementation pointer

- [[../archive/plans/PLAN-79-admin-shell-login-overview|PLAN-79]]
- [[../plans/PLAN-80-admin-moderation-and-shared-list|PLAN-80]]
- [[../archive/plans/PLAN-81-admin-members-and-invitations|PLAN-81]]
- [[../archive/plans/PLAN-82-admin-events-and-reveal|PLAN-82]]
