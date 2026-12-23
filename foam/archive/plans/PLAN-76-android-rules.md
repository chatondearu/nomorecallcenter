# PLAN-76 — Android: rules list and rule form

- **Status**: draft
- **PRD**: [[../../prd/PRD-75-android-screens|PRD-75]]
- **GitHub**: [#76](https://github.com/chatondearu/nomorecallcenter/issues/76)
- **Date**: 2026-12-22

## Summary

Second Android slice. The rules screen lists every personal rule with its lifecycle and a row menu; the shared list gets its own tab; rule creation moves to a full-screen form reached from an extended FAB.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../../decisions/ADR-007-block-ttl-model\|ADR-007]] | TTL presets `1h` `24h` `7d` `30d` `permanent`; the server is the source of truth; renew and make-permanent are server calls |
| [[../../decisions/ADR-003-android-client-stack\|ADR-003]] | Compose Material 3; matcher unchanged |
| [[../../decisions/ADR-009-design-system\|ADR-009]] | Stock components: primary tabs, segmented buttons, filter chips for duration only |
| [[../../decisions/ADR-002-default-list-sources\|ADR-002]] | The bundled list is named "Liste ARCEP", the moderated one "Liste partagée" |

PRD-28 behaviour (allow and block rules, same pattern allowed once per effect) stays.

## Scope

### In scope

Under `android/app/src/main/java/fr/chatondearu/nmcc/`:

- `ui/screens/RulesScreen.kt`; new `ui/screens/RuleFormScreen.kt`
- `ui/components/TtlChipRow.kt`; new `RuleRow`
- `ui/NmccNav.kt` (one route: `rule-form` with optional prefill arguments)
- `network/ApiClient.kt` and `sync/SyncCoordinator.kt`: `renewRule`, `makeRulePermanent` (new functions only)
- `ui/screens/JournalScreen.kt`: the two "open rule creation" actions target the new form
- `design/android-routes.json`

### Out of scope

- "Proposer à la liste partagée" in the row menu (#78)
- Sign-in, stats (#77); server changes (the endpoints exist)

## Technical approach

Reference: `design/prototypes/android/04-rules.html`, `05-rule-form.html`.

1. **List** (AND-03, 07, 10, 11, 20): `PrimaryTabRow` "Personnelles (n)" / "Liste partagée (n)". Personal rules: all of them, sorted by `expiresAt` ascending with permanent last; remove the `ttl` filter (`RulesScreen.kt:286`, `:303` today). `RuleRow` on `ListItem`: headline = formatted pattern (prefix with a trailing ellipsis, exact in full), supporting = "Bloquer · expire dans 3 jours" / "Autoriser · permanente", whole row `toggleable(role = Role.Switch)`, trailing overflow `IconButton` outside the toggle area with a `DropdownMenu`: Prolonger, Rendre permanente (hidden for a permanent rule), Supprimer.
2. **Lifecycle calls**: `POST /api/rules/:id/renew` and `/make-permanent` (see `modules/app/server/api/rules/[id]/`); read each handler for its body and response before writing the client; on success refresh from sync and show a snackbar naming the rule.
3. **Delete** (AND-20): no dialog; delete, then snackbar "Règle supprimée · Annuler"; "Annuler" recreates the rule with the same pattern, match type, effect and preset.
4. **Shared list tab**: entries without ids; source in words ("Liste ARCEP", "Liste partagée"); empty state with its action here, not "actualisez depuis Accueil" (AND-21).
5. **Form** (AND-08, 09): `ExtendedFloatingActionButton` "Ajouter une règle" → `rule-form`. Fields per the prototype: "Pays" (existing dropdown), "Numéro ou début de numéro" with supporting text "Ex. 0783 bloque tous les numéros qui commencent ainsi", `KeyboardOptions(keyboardType = KeyboardType.Phone)`; `SingleChoiceSegmentedButtonRow` "Tous les numéros commençant par… / Ce numéro exact"; segmented "Bloquer / Autoriser"; `TtlChipRow` with one selected style; "Sera enregistré : …" preview kept; when the button is disabled, the reason is shown under the field. Save → back to the list with a snackbar "Règle +33 7 83… ajoutée". Validation error and saved states as in the prototype.
6. **Prefill**: `rule-form?number=…&effect=…&match=exact`; remove the temporary prefill reading added to the inline form by #75.

## Tasks

- [x] Tabs, full list sorted by expiry, counts equal to rows
- [x] `RuleRow` with whole-row switch and overflow menu
- [x] Renew and make-permanent client calls and menu actions
- [x] Delete with undo snackbar
- [x] Shared list tab and empty states
- [x] Full-screen form, FAB, wording, keyboards, segmented choices
- [x] Prefill route; journal sheet rewired
- [x] Glossary and raw-value pass (no ISO date, no id)

As built:

- One row per rule: the national and international copies of a French pattern (`07…`, `337…`) are grouped, and the row's switch and menu act on both. Same for the shared list.
- Form wording follows the prototype ("Début de numéro / Numéro exact", "Ex. 0199…"), as PRD-75 asks.
- "Modifier" (prototype menu) is not built: there is no update endpoint and this plan does not list it.

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| Undo recreates a rule with a new id and a fresh expiry | Accepted and stated in the snackbar's result ("Règle rétablie"); the original expiry is not restored unless the create endpoint takes it |
| Offline: renew fails | Snackbar in French with "Réessayer"; the row keeps its previous state |
| The local store holds rules without `expiresAt` for old presets | Treat a missing expiry as permanent for sorting and wording |

## Test plan

- [x] Unit: sort order (expiring first, permanent last); pattern formatting (prefix ellipsis, exact)
- [x] Unit: duration wording ("expire dans 5 heures", "expire demain", "permanente")
- [ ] Manual on emulator: save a permanent rule, leave and reopen the tab, it is listed; toggle by tapping the label; Prolonger, Rendre permanente, Supprimer + Annuler; form validation; phone keyboard
- [x] Matcher tests unchanged and green

## Verification

- [x] `cd android && ./gradlew :matcher:test :app:assembleDebug`
- [ ] `pnpm ui:parity` (#84) passes; the screens of this slice are registered in `design/parity.json`
- [ ] `pnpm rules:acceptance` still passes (no server change expected)
