# PRD-75 — Android screens

- **Status**: approved
- **GitHub**: [#75](https://github.com/chatondearu/nomorecallcenter/issues/75) (first run, home, journal, settings), [#76](https://github.com/chatondearu/nomorecallcenter/issues/76) (rules), [#77](https://github.com/chatondearu/nomorecallcenter/issues/77) (instance sign-in, statistics) · epic [#68](https://github.com/chatondearu/nomorecallcenter/issues/68)
- **Date**: 2026-12-22
- **Tags**: #product #design #android

## Problem

The audit rated five High and fifteen Medium findings on the app ([`REPORT.md`](../design-audit/REPORT.md), AND-01 to AND-25). The worst, in its ranking:

- **AND-03**: the rules list is filtered by the add form's duration chip, so saved rules seem to vanish.
- **AND-02**: "Simuler un appel" writes fake entries into the real journal, the stats and the diagnostic line.
- **AND-01**: home is eight stacked blocks and six full-width buttons for an app that is glanced at.
- **AND-04**: a wrongly blocked caller cannot be allowed from the journal.
- **AND-05**: sign-in errors are raw payloads and a failed sign-in still reads "Connecté".

The maintainer validated nine prototype pages that resolve them with stock Material 3 components.

## Goals

- [ ] Home is a status screen; setup happens once, in a first run.
- [ ] The journal is where a member corrects a decision.
- [ ] Rules show all rules and their lifecycle; creation is a separate form.
- [ ] Connecting an instance and reading statistics never show a wrong state.
- [ ] Every screen uses the generated scheme (light and dark), the brand icon set and the glossary.

## Non-goals

- Screening, matching, sync and reporting behaviour (ADR-003, PRD-28). No change to what is blocked or sent.
- SMS filtering behaviour (PRD-28 puts it out of scope): only where the switch lives and what it says.
- "Proposer à la liste partagée" (PRD-72, issue #78).
- Dynamic colour, tablets and foldables, a journal search.
- In-app account creation: an invitation is redeemed on the web (PRD-73).

## Breakdown and why it differs from the hand-off

The hand-off listed "Android screens" as one item. Twenty-five findings on nine screens is too large for one reviewable PR, and the screens share files (`NmccNav.kt`, `ApiClient.kt`, `HomeScreen.kt` hands the simulator and SMS to `SettingsScreen.kt`). So it is three issues in a chain, one Android branch at a time:

| Order | Issue | Screens (prototype) | Findings |
| ----- | ----- | ------------------- | -------- |
| 1 | [#75](https://github.com/chatondearu/nomorecallcenter/issues/75) | `01-onboarding`, `02-home`, `03-journal`, `07-settings`, notification tap of `09-system` | AND-01, 02, 04, 06, 11 (settings), 13, 14, 15, 16, 17 (tap), 18, 19, 21 (home, journal), 24, 25 |
| 2 | [#76](https://github.com/chatondearu/nomorecallcenter/issues/76) | `04-rules`, `05-rule-form` | AND-03, 07, 08, 09 (form), 10, 11 (rules), 20, 21 (rules) |
| 3 | [#77](https://github.com/chatondearu/nomorecallcenter/issues/77) | `08-instance`, `06-stats` | AND-05, 07 (stats), 09 (sign-in), 12, 21 (stats), 22, 23, X-01 (app link) |

Home and settings are in the same slice because AND-01 moves the simulator and the SMS control from one to the other: splitting them would ship a build without those two functions.

#75 is blocked by #69 (theme), #71 (icons, logo, notification channel, which also edits `BlockedCallNotifier.kt`) and #84 (UI parity check).

**Maintainer decision, 2026-12-22** (relayed by the orchestrator): Android slices merge only when the UI parity check passes ([[PRD-84-ui-parity-check|PRD-84]]). #75 is therefore blocked by #84, and #76 to #78 through it. Since #84 needs the web kit (#70) for its web specimens, the Android chain now starts after #70 as well. Each slice registers its screens in `design/parity.json` and runs `pnpm ui:parity`.

Findings that span slices (AND-09, AND-11, AND-21, AND-07) close when their last slice merges. X-03, X-04, X-05 and X-06 are applied by each slice on its screens.

## Users & scenarios

| Persona | Scenario |
| ------- | -------- |
| New member | Opens the app, reads one sentence, taps "Activer le filtrage", grants the role, lands on "Protection active". |
| Member | Glances at home: protection state, the mode, the last three calls. |
| Member | A delivery driver was blocked. In the journal they tap the call, then "Autoriser ce numéro". |
| Member | Opens Règles and sees all five rules, the one that expires tomorrow first; extends it from its menu. |
| Member | Mistypes the password; the password field says so. Types a wrong address; the address field says the instance cannot be reached. |
| Member with an invitation | Taps "J'ai une invitation", pastes the link, continues in the browser. |
| Member without an instance | Opens Statistiques: "Cet appareil" works, the two other scopes say to connect an instance. |

## Requirements

### Functional — shared by the three slices (built in #75)

- [ ] Top app bar per screen (logo on home), one snackbar host in the scaffold, list rows as Material 3 list items, one empty-state composable (illustration, one sentence, one action), a status pill with the word, number formatting ("+33 7 83 12 34 56", tabular figures), relative and local dates in French.
- [ ] Bottom bar: `popUpTo(startDestination) { saveState = true }`, `restoreState = true`; icons without content description.
- [ ] Glossary on every string: Bloqué / Autorisé / Analysés, Filtrage d'appels, Adresse de l'instance, Liste partagée, Liste ARCEP, Se déconnecter, nomorecallcenter.

### Functional — #75

- [ ] First run (AND-06): value step, "Activer le filtrage" (system role request), refusal step with the "Applications par défaut" path. Shown once, and again from the inactive card.
- [ ] Home (AND-01, 14, 19): protection card states active, inactive (one action), role unavailable, contacts-only named; last three calls; "Tout l'historique"; neutral empty state.
- [ ] Journal (AND-04, 16): grouped by day; entry sheet with "Autoriser ce numéro" for a blocked call or "Bloquer ce numéro" for an allowed one (opens rule creation prefilled: this number, exact), "Bloquer définitivement" (permanent exact block, snackbar with "Annuler"), "Copier le numéro", and the rule that matched with a link to Règles.
- [ ] Test tool (AND-02): "Tester un numéro" in settings; writes nothing; result inline, labelled as a test; it hosts the "last screened call" diagnostic.
- [ ] Settings (AND-11, 13, 14, 15, 25): sections Filtrage, Notifications, Instance, À propos; whole-row switches; Instance as one row (connect, or e-mail + address + "Se déconnecter" as a text button); SMS as one experimental switch with what is read and that it may not work (no "nothing leaves the phone": `SmsFilterReceiver` queues an event like a blocked call does); refused contacts permission answers with a snackbar and "Ouvrir les réglages"; À propos with version, AGPL-3.0, source, "Liste dérivée des données ARCEP", what the instance receives.
- [ ] Notification tap (AND-17) opens that call in the journal.

### Functional — #76

- [ ] Rules (AND-03, 07, 10, 11, 20): primary tabs Personnelles / Liste partagée; all personal rules sorted by expiry, duration per row in words; whole-row switch; row menu Prolonger, Rendre permanente, Supprimer (snackbar with undo, no dialog).
- [ ] Rule form (AND-08, 09): full screen from an extended FAB; fields and wording of [`05-rule-form.html`](../../design/prototypes/android/05-rule-form.html); segmented buttons for match type and effect, chips for duration only; phone keyboard; disabled-button reason shown; accepts a prefilled number and effect.

### Functional — #77

- [ ] Instance sign-in (AND-05, 09, 23, X-01): four messages on the field they concern; e-mail stored after `me()` succeeds; session-derived status; back in the app bar; small busy indicator with "Connexion…"; right keyboards and password toggle; "J'ai une invitation" sheet that opens the invitation link in the browser.
- [ ] Statistics (AND-07, 12, 21, 22): segmented scopes "Cet appareil", "Mon compte", "Instance"; remote scopes disabled without a session, skeleton while loading, never device numbers under a remote label; proportional bars with counts; one empty state.

### Non-functional

- [ ] Stock Compose Material 3 components and default shapes; a custom widget only where no stock one exists (report 3.4 point 3).
- [ ] Touch targets at least 48 dp; merged semantics on rows with a trailing control.
- [ ] `./gradlew :matcher:test :app:assembleDebug` passes on each slice; matcher tests unchanged.
- [ ] `design/android-routes.json` gains the new routes so `pnpm android:design:capture` covers them.

## Related project memory

- ADRs: [[../decisions/ADR-003-android-client-stack|ADR-003]], [[../decisions/ADR-009-design-system|ADR-009]], [[../decisions/ADR-007-block-ttl-model|ADR-007]], [[../decisions/ADR-010-caller-number-storage|ADR-010]], [[../decisions/ADR-005-auth-model|ADR-005]]
- Audit: [`REPORT.md`](../design-audit/REPORT.md) AND-01 to AND-25, X-03 to X-06, part 3.2 Android, 3.4 point 3
- Prototypes: [`design/prototypes/android/`](../../design/prototypes/android/) pages 01 to 09; kit: hub section "Expression Android"
- Behaviour kept: [[PRD-28-android-allow-and-screening-modes|PRD-28]]; earlier pass: [[PRD-41-rich-visual-pass|PRD-41]]
- Depends on: [[PRD-69-design-tokens-and-web-kit|PRD-69]] (#69), [[PRD-71-brand-identity|PRD-71]]

## Open questions

1. AND-25: whether the app must display the ARCEP attribution is for the maintainer to check against `NOTICE`. The prototype shows it; this PRD ships it.
2. No Android "before" capture exists (no emulator in the audit). The first slice takes one before changing code if an emulator is available.

## Success metrics

- Home shows at most one filled button in any state.
- A rule saved with any duration is visible when the tab is reopened.
- A test never appears in the journal or the stats.
- From a blocked call to an allow rule: two taps and a confirmation.

## Implementation pointer

- [[../archive/plans/PLAN-75-android-home-journal-settings|PLAN-75]]
- [[../archive/plans/PLAN-76-android-rules|PLAN-76]]
- [[../archive/plans/PLAN-77-android-instance-and-stats|PLAN-77]]
