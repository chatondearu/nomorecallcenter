# PLAN-75 — Android: first run, home, journal, settings

- **Status**: in review

## Changes during implementation

- The journal now holds allowed calls too (PRD-75 "Bloquer ce numéro"), with `action` and `source`; device statistics count blocked entries only. The cap stays at 100 entries.
- The journal moved to its own DataStore in `noBackupFilesDir` (no cloud backup, no device transfer); earlier entries are migrated.
- (#98) The event queue and the last screened call moved to that same store. Android backups still hold the rules (with the numbers the user put in them), the list and the settings; the in-app wording says so.
- A journal number is saved as a rule as is (no country expansion); `createPersonalRule` returns the ids it created, which is all "Annuler" deletes.
- SMS switch: a `sms_filter` preference (on by default) that `SmsFilterReceiver` reads, since the app cannot revoke its permission.
- `addLocalRules` no longer treats an off, expired or (for a permanent ask) temporary rule as a duplicate.
- No "Réessayer" snackbar on home: home only reads local data, there is no refresh that can fail.
- The bundled list has no update date, so "À propos" shows the ARCEP attribution without one (`NOTICE` asks for it).
- **PRD**: [[../../prd/PRD-75-android-screens|PRD-75]]
- **GitHub**: [#75](https://github.com/chatondearu/nomorecallcenter/issues/75)
- **Date**: 2026-12-22

## Summary

First Android slice. Lay the shared screen pieces (app bar, snackbar host, list rows, empty state, formatting), add the first run and the journal, reduce home to a status screen, regroup settings and move the test tool and the SMS switch there, and make the notification open its call.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../../decisions/ADR-003-android-client-stack\|ADR-003]] | Kotlin, Compose Material 3, Call Screening role; no behaviour change in screening |
| [[../../decisions/ADR-009-design-system\|ADR-009]] | Generated scheme (#69), role colours, stock M3 components first |
| [[../../decisions/ADR-010-caller-number-storage\|ADR-010]] | The phone journal shows the caller number; nothing new is sent to the instance |
| [[../../decisions/ADR-007-block-ttl-model\|ADR-007]] | Rule TTL presets unchanged |

PRD-28 keeps SMS filtering behaviour out of scope: only placement and wording change.

## Scope

### In scope

Under `android/app/src/main/java/fr/chatondearu/nmcc/`:

- `ui/NmccNav.kt`, `MainActivity.kt` (first-run gate, notification deep link)
- `ui/screens/HomeScreen.kt`, `SettingsScreen.kt`; new `OnboardingScreen.kt`, `JournalScreen.kt`, `AboutScreen.kt`
- `ui/components/` (`ActivityRow.kt` → journal row; new protection card, settings section, empty state, status pill, formatting helpers)
- `prefs/AppPrefs.kt` (first-run flag), `screening/BlockedCallNotifier.kt` (content intent)
- `res/values/strings.xml` if strings are externalised; `design/android-routes.json`

### Out of scope

- `RulesScreen.kt`, the rule form (#76); `LoginScreen.kt`, `StatsScreen.kt`, `ApiClient.kt` error mapping (#77); "Proposer à la liste partagée" (#78)
- Matcher, sync, event reporting, SMS receiver logic

## Technical approach

Reference: `design/prototypes/android/01-onboarding.html`, `02-home.html`, `03-journal.html`, `07-settings.html`, `09-system.html`; kit specimens in the hub, "Expression Android". File and line pointers for today's code are in the audit findings.

1. **Scaffold** (`NmccNav.kt`): one `SnackbarHostState` provided to screens; `TopAppBar` per destination (logo on home); `navigate(route) { popUpTo(graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true }` (AND-18); `Icon(contentDescription = null)` in bar items (AND-24); new routes `onboarding`, `journal`, `journal/{eventKey}`, `about`.
2. **Shared pieces** (`ui/components/`): `JournalRow` on `ListItem`; `EmptyState(illustration, text, action)`; `StatusPill`; `SettingsSection`; `SwitchRow` using `Modifier.toggleable(role = Role.Switch)` with `Switch(onCheckedChange = null)` (AND-11); `formatPhone()` (E.164 → grouped, tabular figures via `fontFeatureSettings = "tnum"`), `formatDay()` ("Aujourd'hui", "Hier", "lun. 14 déc."), `formatRelative()`.
3. **First run** (AND-06): shown when the flag in `AppPrefs` is unset; step 1 value sentence with the "calm" illustration; step 2 `RoleManager.createRequestRoleIntent(ROLE_CALL_SCREENING)` (existing helper in `screening/ScreeningRole.kt`); on refusal, the fallback text and "Ouvrir les applications par défaut".
4. **Home** (AND-01, 14, 19): `ProtectionCard` states from role held / not held / unavailable and contacts-only; inactive state carries the single filled button; three latest `JournalRow`s and "Tout l'historique"; remove role setup block, simulator, SMS block, "Actualiser", the bottom `statusMessage` line.
5. **Journal** (AND-04, 16): `LazyColumn` with day headers; `ModalBottomSheet` per entry: "Autoriser ce numéro" / "Bloquer ce numéro" navigates to the rules route with prefill arguments (number, exact, effect) that today's inline form reads as initial state (#76 moves the prefill to the new form); "Bloquer définitivement" calls `SyncCoordinator.createPersonalRule` (exact, block, permanent) then a snackbar with "Annuler" (delete); "Copier le numéro"; "Règle appliquée" row linking to rules.
6. **Test tool** (AND-02): in settings, "Tester un numéro" opens a sheet; it calls the matcher and prints "Test : ce numéro serait bloqué par …" inline. Remove the journal append and the last-screen overwrite (`HomeScreen.kt:351-374` today). The "Dernier appel analysé" diagnostic is shown here, with a neutral empty text.
7. **Settings** (AND-13, 14, 15, 25): four `SettingsSection`s; Instance row opens `login` or shows e-mail, address and a text button "Se déconnecter" (keep today's derivation; #77 makes it session-based); remove the address field and "Enregistrer l'URL"; SMS `SwitchRow` "Filtrer aussi les SMS (expérimental)" requesting `RECEIVE_SMS` / `READ_SMS` on enable, with the supporting text of the prototype; contacts permission refusal → snackbar "Ouvrir les réglages"; About screen.
8. **Notification** (AND-17): `PendingIntent` to `MainActivity` with the event key; `MainActivity` routes to `journal/{eventKey}`, which opens the sheet.

## Tasks

- [x] Scaffold: snackbar host, app bars, back-stack fix, routes
- [x] Shared components and formatting helpers (+ unit tests for the helpers)
- [x] First run and its flag
- [x] Home reduced to card + last calls
- [x] Journal screen and entry sheet
- [x] Test tool in settings, writing nothing
- [x] Settings sections, SMS switch, contacts refusal snackbar, About
- [x] Notification content intent
- [x] Glossary and raw-value pass on these screens (X-03, X-04)
- [x] `design/android-routes.json`; no emulator capture taken (JVM shots from `ScreenCaptureTest`)
- [x] CI captures (PR #93 review): with the first Android screen registered in `design/parity.json`, add a JDK 17 + gradle capture step to the `captures` job of `.github/workflows/ui-parity.yml`. Today neither that job nor `pnpm ui:parity:captures` produces Android product shots, so the sheets would say "no product capture" and stay green, missing [[../../prd/PRD-84-ui-parity-check|PRD-84]] goal 3
- [x] `TtlChipRow` selected chip (PR #93 review): use `secondaryContainer` / `onSecondaryContainer` (`chip.selected` in `design/tokens/component-roles.json`) instead of `primary` / `onPrimary`. The parity gate cannot see this override ([[../../decisions/ADR-013-ui-parity-gate|ADR-013]], Limits)

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| The inline rule form does not read prefill arguments yet | Minimal change in `RulesScreen.kt`: initial state from nav arguments only; #76 owns the rest of that file |
| Journal entries have no stable id for the deep link | Use the timestamp + number already stored in the journal as the key; fall back to opening the journal when no entry matches |
| Removing "Actualiser" hides a sync failure | Home already refreshes on resume (`HomeScreen.kt:196-207`); a failed refresh shows a snackbar with "Réessayer" |
| First-run flag loops when the role is refused | The flag is set when the first run is left, whatever the answer; the inactive card offers the same action |

## Test plan

- [x] Unit: `formatPhone`, `formatDay`, `formatRelative` (French locale, day boundaries)
- [x] Unit or instrumented: a test of the number tool leaves the journal store unchanged
- [ ] Manual on emulator: first run granted / refused; home in its five states; entry sheet actions; settings switches by tapping the label; notification tap; Back from each tab leaves the app after returning to home
- [ ] TalkBack: a settings row reads label, state and "interrupteur" once

## Verification

- [x] `cd android && ./gradlew :matcher:test :app:assembleDebug`
- [ ] `pnpm ui:parity` (#84) passes; the screens of this slice are registered in `design/parity.json`
- [ ] `pnpm android:emulator:daemon` → `pnpm android:design:capture` when available, else stated in the PR
