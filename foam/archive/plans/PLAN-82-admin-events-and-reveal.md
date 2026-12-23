# PLAN-82 — Admin: events table with recorded reveal

- **Status**: draft
- **PRD**: [[../../prd/PRD-79-admin-console|PRD-79]]
- **GitHub**: [#82](https://github.com/chatondearu/nomorecallcenter/issues/82)
- **Date**: 2026-12-22

## Summary

Vertical slice: the feed returns the member e-mail and takes filters; the events page becomes a table whose new rows wait behind a banner, with a reveal dialog that names the event and says the reveal is recorded, and a "Révélé · consigné" mark on a revealed row.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../../decisions/ADR-011-admin-reveal-is-recorded\|ADR-011]] | Decision 2: the UI says before the action that the reveal is recorded. Decision 3: a revealed number is shown as revealed |
| [[../../decisions/ADR-010-caller-number-storage\|ADR-010]] | One admin, one event, one number; the list shows prefix and hash only; no bulk reveal |
| [[../../decisions/ADR-006-mvp-stats-surface\|ADR-006]] | Near-live poll feed; retention window unchanged |
| [[../../decisions/ADR-009-design-system\|ADR-009]] | Kit components, status roles with the word, no `window.confirm` |

## Scope

### In scope

- `modules/app/server/api/admin/events/feed.get.ts` (member e-mail, filters)
- `modules/admin/app/pages/events.vue`
- `scripts/stats-acceptance.sh`, `doc/api.md`, `design/routes.json`

### Out of scope

- The reveal record and the feed's `reveal` field (#72, a blocker of this issue)
- A reveal log page; notifying the member; pagination

## Technical approach

Reference: `design/prototypes/admin/05-events.html`.

1. **Feed**: join `users` → `memberEmail`; optional query `action` (`screened` | `blocked` | `allowed`) and `userId` (uuid), validated, applied in SQL; return also the list of members that have events (id, e-mail) for the filter control, or reuse `GET /api/admin/members` if #81 has merged (do not depend on it).
2. **Table** (ADM-07): kit `DataTable`: Heure (local, "14:02:05", day header or date when not today), Membre (e-mail), Préfixe (tabular), Statut (`StatusPill`: Analysé / Bloqué / Autorisé, each with the pill variant the prototype gives it), Empreinte (first 8 characters, muted, copy button), action.
3. **Stable list** (ADM-06): poll every 5 s into a buffer; rows already shown do not move; when the buffer has newer events show "N nouveaux événements · Afficher" above the table; clicking merges them. The live region announces the banner, not every poll.
4. **Reveal**: "Révéler le numéro" → kit `Dialog` "Révéler le numéro de cet appel ?", body naming member, time and prefix, and the prototype's sentence stating that the reveal is recorded (ADR-011 decision 2); confirm "Révéler le numéro". On success the row shows the number (tabular), "Révélé · consigné" and "Masquer" (hides the number locally; the record stays). A row whose feed `reveal` is set shows "Déjà révélé le … par …" before any new reveal. On failure: no number, French message through `apiErrorMessage`.
5. **Filters** (ADM-14): status segmented control and member select; "N événements" count; "Effacer les filtres"; filters are query parameters of the feed and of the page URL.
6. **Empty and error states**: `EmptyState` for no event and for no match; a failed poll keeps the list and shows a stale banner (same pattern as the overview in #79).

## Tasks

- [x] Feed: `memberEmail`, `action` and `userId` filters
- [x] Table with status pills, short hash with copy
- [x] New-events banner; stable rows
- [x] Reveal dialog, revealed row, "Masquer", "Déjà révélé" line
- [x] Filters with count and clear
- [x] `stats-acceptance.sh`: feed filters; `memberEmail` present (written, not run yet)
- [x] `doc/api.md`

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| The feed field of #72 differs from what this page expects | The "Déjà révélé … par …" line is the only UI that depends on it; follow PRD-72 (answers confirmed on 2026-12-22) and the merged #72 |
| A revealed number stays on screen | "Masquer" per row; revealed numbers are held in page memory only and are gone on reload |
| Filter by member leaks e-mails to the admin | Admins already see members in #81; no new exposure |

## Test plan

- [ ] `pnpm stats:acceptance`: filter by action and by member; a member gets 403
- [ ] `pnpm design:capture`: table, new-events banner, reveal dialog, revealed, filters at 1440 and 375, light and dark
- [ ] Manual: with events arriving, the row under the pointer does not move; reveal then reload shows "Déjà révélé"
- [ ] Keyboard: dialog focus trap, Escape cancels, focus returns to the row action

## Verification

- [ ] `pnpm install`, `pnpm smoke`, `pnpm stats:acceptance`, `pnpm admin:acceptance`, `pnpm test`, `pnpm typecheck`, `pnpm build`
- [ ] `pnpm ui:parity` (#84) passes; `/events` is registered in `design/parity.json`
