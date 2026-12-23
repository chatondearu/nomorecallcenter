# PLAN-78 — Android: propose to the shared list

- **Status**: draft
- **PRD**: [[../../prd/PRD-72-shared-list-proposal-and-recorded-reveal|PRD-72]]
- **GitHub**: [#78](https://github.com/chatondearu/nomorecallcenter/issues/78)
- **Date**: 2026-12-22

## Summary

Add "Proposer à la liste partagée" to the journal entry sheet (blocked calls) and to the rule row menu (block rules). The server endpoint and half of the client already exist.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../../decisions/ADR-001-mvp-product-constraints\|ADR-001]] | Shared lists are moderated: a proposal never publishes by itself |
| [[../../decisions/ADR-007-block-ttl-model\|ADR-007]] | A proposal does not change the member's personal rule |
| [[../../decisions/ADR-005-auth-model\|ADR-005]] | A session is required to propose |

PRD-28: shared lists are block-only; allow rules stay personal.

## Scope

### In scope

Under `android/app/src/main/java/fr/chatondearu/nmcc/`:

- `network/ApiClient.kt`: `propose(baseUrl, pattern, matchType)` next to the existing `propose(baseUrl, personalRuleId)` (line 228 today)
- `sync/SyncCoordinator.kt`: `proposeNumber(number)` next to `proposeToGlobal(personalRuleId)` (line 68 today)
- `ui/screens/JournalScreen.kt` (sheet action), `ui/screens/RulesScreen.kt` (menu item)

### Out of scope

- Server changes (`POST /api/proposals` already takes both forms and refuses allow rules)
- Showing the member the fate of a proposal
- The admin queue (#80)

## Technical approach

1. **Client**: the new `propose` overload posts `{ pattern, matchType: "exact" }`; reuse the JSON and error handling of the existing one.
2. **Journal sheet** (`03-journal.html`): a `ListItem` action with the group icon between "Bloquer définitivement" and "Copier le numéro", shown only when the entry's outcome is blocked.
3. **Rule menu** (`04-rules.html`): a `DropdownMenuItem` shown only when the rule's effect is block.
4. **No session**: the item is disabled with supporting text "Connectez une instance pour proposer" (uses `isSignedIn()` from #77).
5. **Feedback**: snackbar "+33 4 65 71 00 23 proposé à la liste partagée" or, for a rule, its formatted pattern; on failure "La proposition n'a pas pu être envoyée · Réessayer". A 400 for an allow rule cannot happen from the UI; if it does, the generic failure message is shown.

## Tasks

- [x] `ApiClient.propose(pattern, matchType)`, `SyncCoordinator.proposeNumber`
- [x] Journal sheet action (blocked only)
- [x] Rule row menu item (block only; sends `personalRuleId` per PRD-72, the pattern for a rule made offline)
- [x] Disabled state without a session; snackbars

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| A member proposes the same number many times | The server accepts duplicates today; the admin queue counts proposers (#80). No client-side limit in this issue (PRD-72 open question 2) |
| A journal number is not in the normalised form the server expects | Send the stored E.164 number; the server's `normalizePattern` validates it; a 400 gives the generic failure |

## Test plan

- [x] Unit: visibility rule (blocked call → shown, allowed call → hidden; block rule → shown, allow rule → hidden)
- [ ] Manual against a local instance (`doc/local-development.md`): propose from the journal and from a rule, then `GET /api/proposals` as admin lists both
- [ ] Signed out: the item is disabled with its explanation

## Verification

- [x] `cd android && ./gradlew :matcher:test :app:assembleDebug`
- [ ] `pnpm ui:parity` (#84) passes
- [ ] `pnpm rules:acceptance` still passes
