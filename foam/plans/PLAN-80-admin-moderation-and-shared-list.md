# PLAN-80 — Admin: moderation with evidence, shared list page

- **Status**: implemented, in review (2026-12-23)
- **PRD**: [[../prd/PRD-79-admin-console|PRD-79]]
- **GitHub**: [#80](https://github.com/chatondearu/nomorecallcenter/issues/80)
- **Date**: 2026-12-22

## Summary

Vertical slice: the proposals API gains evidence and an undo, a shared-list API lists and removes approved patterns, and two pages use them — the moderation queue (dialog on approve, undo toast, history tab) and a new "Liste partagée" page.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../decisions/ADR-001-mvp-product-constraints\|ADR-001]] | Shared list entries come from moderated proposals; nothing auto-publishes |
| [[../decisions/ADR-002-default-list-sources\|ADR-002]] | ARCEP seed entries keep their source and attribution; they are not edited from the admin |
| [[../decisions/ADR-007-block-ttl-model\|ADR-007]] | A proposal never changes the proposer's personal rule |
| [[../decisions/ADR-010-caller-number-storage\|ADR-010]] | Evidence is counted from prefixes; no clear number in this page |
| [[../decisions/ADR-009-design-system\|ADR-009]] | Kit components, no `window.confirm`, role colours |

## Scope

### In scope

- `modules/app/server/api/proposals/index.get.ts`, new `proposals/[id]/reopen.post.ts`
- New `modules/app/server/api/admin/list-entries/index.get.ts`, `[id].delete.ts`; `server/utils/list-revision.ts` (deactivate helper)
- `modules/admin/app/pages/proposals.vue`, new `pages/shared-list.vue`; `layouts/default.vue` (one nav item)
- `scripts/rules-acceptance.sh`, `scripts/lists-acceptance.sh`, `doc/api.md`, `design/routes.json`

### Out of scope

- A schema change (none is needed, see below), the Android propose action (#78), invitations and events pages

## Technical approach

Reference: `design/prototypes/admin/03-moderation.html`, `06-shared-list.html`.

1. **Evidence** (`GET /api/proposals`): join `users` for `proposedByEmail` and `reviewedByEmail`; `proposerCount` = distinct `proposedBy` among pending proposals with the same pattern; `matchingCalls30d` = count of `call_events` in the last 30 days whose `prefix` matches the pattern. `call_events.prefix` holds 2 to 8 digits: when the pattern is longer than a stored prefix, the count is a lower bound or unknown — return `matchingCalls30d: number | null` plus `matchingCallsExact: boolean` and let the page print "au moins N" or hide the figure (PRD-79 open question 1; state the choice in the PR). Coverage ("10 000 numéros") is computed in the page from the pattern length for French numbers; exact match → "Numéro exact".
2. **Undo** (`POST /api/proposals/:id/reopen`): admin only; allowed from `approved` or `rejected`; sets `pending`, clears `reviewedBy` / `reviewedAt`. From `approved`: `deactivateSharedEntry(pattern)` sets `active = false` and a new revision on the entry whose `source` is `proposal`, and bumps `LISTS_REVISION_KEY`, in one transaction. 409 when the proposal is already pending.
3. **Shared list API**: `GET /api/admin/list-entries` → active entries with `source = 'proposal'`, joined to the latest approved proposal of the same pattern for match type, approver e-mail and proposer e-mail, plus `blockedCalls30d` (same counting rule as above) and the member count for the header line. `DELETE /api/admin/list-entries/:id` → tombstone + revision bump (same helper); refuses an entry whose source is not `proposal`. `GET /api/lists/sync` already returns tombstones for `since > 0`; check that the Android sync removes a tombstoned entry (`SyncCoordinator` / `LocalRuleStore`) and state the result in the PR.
4. **Moderation page**: kit `Tabs` "En attente (n)" / "Traitées"; `DataTable` rows per the prototype (Motif, Proposé par, Reçue + evidence line); "Approuver" → kit `Dialog` titled "Bloquer {pattern} pour tous les membres ?", body with reach, "Préfixe large" pill on the row and a warning banner in the dialog for a broad prefix (the prototype flags a 100-million prefix and not a 10 000 one; the threshold in between is not specified: use "one million numbers or more" and state it in the PR), confirm "Approuver et bloquer"; "Rejeter" one click; both → `Toast` "{pattern} ajouté à la liste partagée" / "Proposition {pattern} rejetée" with "Annuler" calling reopen; 5 s polling like the other pages, paused while a dialog is open; no filled "Actualiser"; pattern as plain text; `EmptyState` when the queue is empty.
5. **Shared list page** (`/shared-list`): `PageHeader` with "Examiner les propositions"; header line "N motifs · appliqués sur le téléphone des M membres à chaque synchronisation"; table columns of the prototype; "Retirer" → `Dialog` "Retirer {pattern} de la liste partagée ?" with the effect sentence, confirm "Retirer de la liste"; the line about the Liste ARCEP.
6. **Nav**: add "Liste partagée" to the sidebar after Modération.

## Tasks

- [x] `GET /api/proposals` evidence fields
- [x] `reopen` endpoint and `deactivateSharedEntry` helper
- [x] List-entries read and delete endpoints
- [x] Moderation page: tabs, table, approve dialog, reject, undo toast, polling, empty state
- [x] Shared list page and nav item
- [x] Acceptance scripts: approve → reopen → entry inactive and revision bumped; remove → tombstone in `lists/sync?since=`
- [x] `doc/api.md`

## Implementation notes

- Android honours tombstones: `LocalRuleStore.applyListSync` removes an inactive entry by id when `since > 0`.
- Call counts use the event prefix, and `number_hash` for a full number (PRD-79 open question 1).
- Phones match every shared entry as a prefix, so a short "exact" pattern is shown as a prefix.
- A removal leaves the proposal `approved`; `list_entries.created_at` is reset on reactivation so that older approvals no longer hold the entry.
- Not run by the worker: `admin:acceptance` (ports held), `smoke`, `ui:parity`, design captures, keyboard check.

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| Two approved proposals share a pattern; undoing one deactivates the entry the other justified | Deactivate only when no other approved proposal holds the same pattern; test it |
| An approved pattern equals an ARCEP seed pattern (the upsert rewrote its source to `proposal`) | Known behaviour of `applyProposalToSharedList`; do not change it here; note it in the PR if the seed data makes it reachable |
| Evidence queries are slow on a large `call_events` | 30-day window uses `call_events_occurred_idx`; the queue is small; measure once with the seeded data |
| Old Android builds ignore tombstones | Verify in code (task 3); if they do, a full resync (`since=0`) already omits inactive entries |

## Test plan

- [ ] `pnpm rules:acceptance`: propose ×2 members → list shows `proposerCount` 2 → approve → reopen → proposal pending, entry inactive
- [ ] `pnpm lists:acceptance`: remove an entry → `lists/sync?since=<rev>` returns it with `active: false`; a member gets 403 on both admin endpoints
- [ ] `pnpm design:capture`: queue, approve dialog (broad prefix), toast, Traitées, empty; shared list entries, remove dialog; 1440 and 375, light and dark
- [ ] Keyboard: dialog traps focus, Escape cancels, focus returns to the row button

## Verification

- [ ] `pnpm install`, `pnpm smoke`, `pnpm rules:acceptance`, `pnpm lists:acceptance`, `pnpm admin:acceptance`, `pnpm test`, `pnpm typecheck`, `pnpm build`
- [ ] `pnpm ui:parity` (#84) passes; `/proposals` and `/shared-list` are registered in `design/parity.json`
