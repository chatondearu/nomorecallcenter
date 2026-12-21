# Design audit — Android app, admin, public site (phase 1 of 2)

- **Status**: analysis complete, no product code changed
- **Date**: 2026-12-21
- **Tags**: #design #ux #audit
- **Method**: skill `cda-design-principles` (per-element protocol, severity scale, findings template)
- **Brief confronted**: [`DESIGN.md`](../../DESIGN.md), [ADR-009](../decisions/ADR-009-design-system.md), [ADR-010](../decisions/ADR-010-caller-number-storage.md), [PRD-28](../prd/PRD-28-android-allow-and-screening-modes.md), [PRD-31](../prd/PRD-31-md3-ui-pass.md), [PRD-41](../prd/PRD-41-rich-visual-pass.md)

## Progress

| Step | State |
| ---- | ----- |
| Foam protocol (index, ADR-009/010, PRD-28/31/41, GitHub issues) | done — no open design issue, all design issues #31–#45 closed |
| Source read: Android (`ui/`, notifier, manifest, theme) | done |
| Source read: admin (5 pages, 2 layouts), public site (`app.vue`), shared kit (7 components, Uno preset) | done |
| Captures (web 375/768/1440, Android emulator) | **not captured** — see limits |
| Report parts 1–4 | done |

## Method and limits

Read every UI file listed in part 1, walked each element through the skill's element protocol, and rated with its severity scale. Principle keys: **N** Norman, **K** Krug, **RUI** Refactoring UI, **L** Laws of UX, **AF** About Face, **M** Microcopy, **NN1–NN10** Nielsen, **M3** Material Design 3.

Limits a reader must know:

1. **No rendered evidence.** The worktree has no `node_modules`, nothing listens on `:3000` / `:3001`, and no emulator was started. Every finding comes from source. Layout and spacing judgments that need pixels are marked *to confirm on capture*.
2. **Contrast figures are computed by hand**, not measured. Web roles are derived from the MD3 tone mapping of `SchemeTonalSpot` (contrast between two tones depends only on L\*). Android roles are computed from the hex values in `Color.kt`. A script that would have printed the exact generated hex values was denied by the worker guard (`node` with a scratchpad path); it was not retried. Phase 2 step 0 re-checks these numbers on a real capture.
3. **No user testing.** Severity is rated on likely impact and frequency (K, usability testing: fix the worst first, then re-test).

## Summary

| Severity | Count | Where |
| -------- | ----- | ----- |
| Blocker | 2 | X-01 invite redemption has no UI · ADM-01 primary button label unreadable on web |
| High | 10 | X-02 · AND-01…05 · ADM-02…04 · SITE-01 |
| Medium | 25 | see part 2 |
| Low | 14 | see part 2 |

Top five, ranked:

1. **X-01 (Blocker)** — an invited person cannot join: the admin shows a raw token, the returned link targets a POST API endpoint, and neither the app nor the web has a sign-up screen.
2. **ADM-01 (Blocker, computed)** — every web primary button renders a white label on a light mint container, about 1.3:1. Root cause is **X-02**: web and Android render different colours under the same MD3 role names.
3. **AND-03 (High)** — the Rules list is filtered by the *form's* duration chip, so saved rules seem to vanish and the tab count disagrees with the list.
4. **AND-02 (High)** — "Simuler un appel" writes fake entries into the real journal, the stats, and the "Dernier appel filtré" diagnostic.
5. **ADM-02 (High)** — approving a proposal is one click, instance-wide and has no undo; the confirmation sits on the harmless action (reject).

---

## Part 1 — Screen inventory

### Android (`android/app/src/main/java/fr/chatondearu/nmcc/`)

Shell: single activity, `Scaffold` + bottom `NavigationBar` (4 destinations), no top app bar. Capture routes: `design/android-routes.json`.

| # | Screen | Route | File | States present in code |
| - | ------ | ----- | ---- | ---------------------- |
| A1 | Shell / navigation | — | `ui/NmccNav.kt` | bar hidden on `login` |
| A2 | Accueil | `home` (start) | `ui/screens/HomeScreen.kt` | role held / not held / unavailable; journal empty / filled; SMS granted / denied / denied-hard; test result |
| A3 | Règles — Personnelles | `rules` (default tab) | `ui/screens/RulesScreen.kt` | form; list filtered by TTL; empty per TTL; delete dialog; message line |
| A4 | Règles — Liste FR | `rules` (tab) | `ui/screens/RulesScreen.kt` | list (36 bundled entries + synced); empty |
| A5 | Statistiques | `stats` | `ui/screens/StatsScreen.kt` | scope device / personal / instance; error line; empty texts; no loading |
| A6 | Paramètres | `settings` | `ui/screens/SettingsScreen.kt` | signed-in / not; "Enregistré" |
| A7 | Connexion | `login` (from Settings only) | `ui/screens/LoginScreen.kt` | idle / loading / error; auto-redirect when a session exists |
| A8 | Notification "Appel bloqué" | system | `screening/BlockedCallNotifier.kt` | off by default |
| A9 | Launcher icon, app label | system | `res/drawable/ic_launcher.xml`, `res/values/strings.xml` | — |
| — | Shared composables | — | `ui/components/ActivityRow.kt`, `ui/components/TtlChipRow.kt`, `ui/theme/Color.kt`, `ui/theme/Theme.kt` | light scheme only |

Not in the app (confronted with `DESIGN.md` § "Missing vs PRD"): first-run onboarding for the Call Screening role, invite redemption / sign-up, journal detail or actions, About.

### Admin (`modules/admin/app/`, dev `:3001`, routes in `design/routes.json`)

| # | Page | Route | File | States present in code |
| - | ---- | ----- | ---- | ---------------------- |
| D1 | Shell (sidebar, mobile "Menu", skip link) | all but `/login` | `layouts/default.vue` | nav open / closed below `md` |
| D2 | Connexion administrateur | `/login` | `pages/login.vue` + `layouts/auth.vue` | idle / pending / error; `?error=admin` |
| D3 | Vue d'ensemble | `/` | `pages/index.vue` | loading / error / data; 5 s polling |
| D4 | Modération | `/proposals` | `pages/proposals.vue` | loading / error / list / empty; per-row busy; `window.confirm` on reject |
| D5 | Membres (invitations) | `/invites` | `pages/invites.vue` | form / pending / error / created |
| D6 | Événements | `/events` | `pages/events.vue` | loading / error / list / empty; 5 s polling; `window.confirm` on reveal; revealed number |

Not in admin: member list, invitation list or revoke, shared-list management, proposal history, error / 404 page (Nuxt default).

### Public site (`modules/app/app/`, dev `:3000`)

| # | Page | Route | File | States present in code |
| - | ---- | ----- | ---- | ---------------------- |
| S1 | Landing (header, hero + phone mock, 3 steps, instance address, footer) | `/` | `app/app.vue` | copy idle / copied / failed |

`@nmcc/app` has no `pages/` directory: `/` is the only HTML surface; everything else under it is `/api/**`.

### Shared web kit (`modules/shared/app/components/`)

`ProtectionCard`, `StatTile`, `EventRow`, `FilledButton`, `OutlinedField`, `TtlChips`, `EffectChips`. `TtlChips` and `EffectChips` are used by no page.

---

## Part 2 — Findings

Format: the skill's findings template. IDs: `X` cross-surface, `AND` Android, `ADM` admin, `SITE` public site. Within each surface, findings are ranked Blocker → Low.

### Cross-surface

### X-01. An invitation cannot be redeemed through any UI — Blocker
- Screen: admin `/invites` (created state) · Android `login` · site `/`
- Element: the hand-off after "Invitation créée"
- Principle: gulf of execution (N, gulfs of execution and evaluation); a confirmation states the result and offers the next step (M, confirmations); design for the goal, not the feature (AF, goals)
- Current: the admin panel shows only the token (`pages/invites.vue:124-127`). The API also returns `url`, but it is `…/api/auth/sign-up/email?invite=<token>` (`server/api/invites/index.post.ts:46`), a POST endpoint, not a page. A search for `sign-up` / `inviteToken` in `android/`, `modules/admin/app` and `modules/app/app` finds nothing: the app only signs in, the site says "Aucun compte n'est créé ici". The first admin account has the same gap. Joining an instance needs a hand-written HTTP request.
- Proposed: one web page on the instance, `/rejoindre?invitation=<token>` (e-mail prefilled when bound, password, "Créer mon compte"), ending on a success screen: "Compte créé", app download, instance address with Copier. Admin success panel shows that link with Copier and the expiry date. Android login gains "J'ai une invitation". New screen: goes through intake (see part 4, decisions).

### X-02. Same role names, different colours on web and Android — High
- Screen: all
- Element: colour tokens
- Principle: consistency and standards (NN4); colour roles, not raw hues (M3, styles: color roles)
- Current: Android hard-codes the Stitch snapshot (`ui/theme/Color.kt:9-39`): `primary #004A3C`, `primaryContainer #1A6352` (dark) with `onPrimaryContainer #97DCC7`. The web never reads `tokens.light`: `unocss/m3.ts:68-87` regenerates the scheme from the seed with `SchemeTonalSpot`, where `primary` is tone 40 (≈ `#226958`, the snapshot's own `surfaceTint`) and `primaryContainer` is tone 90 (light mint). So `primary-container` is a dark pine block on the phone and a pale mint block in the browser. `DESIGN.md:30` ("Same MD3 role names and hex values on all three") and PRD-31's success metric ("primary `#004a3c`") do not hold on web. ADR-009 decision 4 (export Android tokens at build time from the shared JSON) was never built; `statusWatch` is missing on Android.
- Proposed: one generator, one output, two exports. See part 3.

### X-03. One thing, several names — Medium
- Screen: all
- Element: labels and status words
- Principle: same term for the same thing everywhere (NN4; M, plain language)
- Current: a rejected call is "Rejeté" (Android row), "BLOQUÉ" (simulator), "bloqué" (last-screen line), "Bloqué" (admin feed), "Silencieux" (site mock), "Rejet silencieux" (card). A screened call is "Filtré", which a French reader takes for "blocked". The server address is "URL de l'instance" (Android) and "URL de l'API" (site). The shared list is "Liste FR" (Android tab), "liste partagée" (admin), "liste globale" (`DESIGN.md:93`). The product is "No More Call Center" (launcher, login), "NoMoreCallCenter" (Home messages), "nomorecallcenter" (web). Sign-out is "Se déconnecter" (Android) and "Déconnexion" (admin).
- Proposed: adopt the glossary in part 3 and apply it on all three surfaces.

### X-04. Raw machine values reach the user — Medium
- Screen: Android Home, Rules, Login, Stats · admin Modération, Événements, Membres
- Element: timestamps, ids, enums, server messages
- Principle: match between system and the real world (NN2); error messages in plain language (NN9; M, error messages)
- Current: ISO instants in "Dernier appel filtré" (`HomeScreen.kt:175`) and in rule expiry (`RulesScreen.kt:291`, "expire 2026-12-28T10:00:00.000Z"); list entry ids as subtitle (`RulesScreen.kt:319`, "liste · <id>"); `matchType` printed as `prefix` / `exact` (`proposals.vue:122`); member shown as a truncated UUID (`events.vue:137`); English server `statusMessage` shown in French pages (`Proposal is already approved`, `expiresInDays must be between 1 and 365`).
- Proposed: relative or local dates ("expire le 28 déc.", "aujourd'hui 14:02"), no ids in UI, enum labels ("Préfixe", "Numéro exact"), member e-mail instead of UUID, client-side French message per status code with the server text kept for logs.

### X-05. No dark theme on any surface — Medium
- Screen: all
- Element: theme
- Principle: support dark theme (M3, styles: color roles)
- Current: Android builds `lightColorScheme` only (`ui/theme/Theme.kt:7-45`, `themes.xml:3` parent `Material.Light`). The web generates dark variables under `.dark` (`unocss/preset.ts:41-43`) but nothing ever sets that class, and several templates use the static palette (`text-primary`, `text-error`, `bg-primary`) that would not follow it.
- Proposed: Android `isSystemInDarkTheme()` with the generated dark scheme; web `@media (prefers-color-scheme: dark)` instead of `.dark`; templates use `system-*` roles only.

### X-06. Feedback is static text, often far from the action — Medium
- Screen: Android Home, Rules, Settings · admin Modération
- Element: result messages
- Principle: immediate, visible feedback next to the action (N, mapping and feedback); visibility of system status (NN1); snackbar for brief non-blocking confirmation (M3, components: snackbars)
- Current: Home prints `statusMessage` as `bodySmall` at the very bottom of a seven-section scroll (`HomeScreen.kt:440-442`) for actions triggered at the top. Settings shows "Enregistré" forever once set (`SettingsScreen.kt:178-180`). Rules prints success and failure in the same unstyled line (`RulesScreen.kt:277-283`). Admin approve removes the row with no message.
- Proposed: one snackbar / toast pattern per platform, with the object named ("Règle +33783 ajoutée", "+33162 ajouté à la liste partagée · Annuler").

---

### Android

### AND-01. Home is a diagnostic console, not a status screen — High
- Screen: `home`, all states
- Element: page structure and buttons
- Principle: one clear primary per view (RUI, hierarchy; M3, button hierarchy); match density to posture — this app is daemonic, its home is glanced at (AF, posture); every extra unit competes with the relevant ones (NN8)
- Current: eight stacked blocks (intro, status card, role setup, last call, activity, simulator, SMS, refresh) with three filled and three outlined full-width buttons (`HomeScreen.kt:277-298`, `344-383`, `400-414`, `424-439`). Setup controls stay after setup is done; the filled button becomes "Confirmer le rôle de filtrage". Everything is 16 dp apart, so headings are no closer to their content than to the previous block (L, proximity).
- Proposed: Home = protection card (state, mode, and its single action when inactive) + last three journal rows + "Tout l'historique". Role setup moves to first-run and into the card's inactive state. Simulator ("Tester un numéro") and SMS move to Settings. Remove "Actualiser" (the screen already refreshes on resume, `HomeScreen.kt:196-207`).

### AND-02. The simulator fabricates real-looking history — High
- Screen: `home`, "Simuler un appel"
- Element: "Vérifier ce numéro" result
- Principle: the screen must let the user predict and trust system state (N, conceptual models); visibility of system status (NN1)
- Current: a simulated block is appended to the real journal (`HomeScreen.kt:351-357`) and overwrites "Dernier appel filtré" (`:365-374`, `source: simulate` is stored but never shown). It then counts in "Rejetés · 7 j / 30 j" and the bar chart. The same screen tells the user that an empty "Dernier appel filtré" means the role is not active (`:303`), so one simulation hides exactly the failure that line exists to reveal.
- Proposed: simulation writes nothing; it shows its result inline as a labelled test ("Test : ce numéro serait bloqué par +33783"). If history must keep it, tag rows "Test" and exclude them from counts.

### AND-03. The rule list is filtered by the form's duration chip — High
- Screen: `rules`, tab Personnelles
- Element: "Durée" chips and the list below
- Principle: controls affect what they sit with (N, mapping); visibility of system status (NN1); recognition rather than recall (NN6)
- Current: the same `ttl` state is the new rule's duration and the list filter (`RulesScreen.kt:248`, `:286`, `:303`). The tab reads "Personnelles (5)" while the list shows only the rules whose preset equals the selected chip (default `7j`), else "Aucune règle pour cette durée". A user who saved a permanent rule yesterday opens the tab and does not see it.
- Proposed: list every personal rule, sorted by expiry, duration shown per row. The duration chips belong to the add form only.

### AND-04. A journal entry offers no action — High
- Screen: `home` and `stats`, "Activité récente"
- Element: `ActivityRow`
- Principle: recognition rather than recall (NN6); remove work that serves the tool (AF, excise); user control and freedom (NN3)
- Current: rows are static (`ui/components/ActivityRow.kt:39-80`). With silent reject as the default, a wrongly blocked caller is the product's worst case; to fix it the user must memorise the number, open Règles, pick the country, retype the digits, choose Exact, Autoriser, a duration.
- Proposed: tapping a row opens a bottom sheet: "Autoriser ce numéro" (prefilled allow rule), "Bloquer définitivement", copy number, matched rule with a link to it.

### AND-05. Sign-in failures show raw payloads, and a failed sign-in still reads "Connecté" — High
- Screen: `login` error state · `settings` account line
- Element: error text, account status
- Principle: say what happened, why, and how to fix it (NN9; M, error messages); visibility of system status (NN1)
- Current: the error line prints the exception message (`LoginScreen.kt:105`), which is the raw HTTP body or an English fallback (`ApiClient.kt:112` "Sign-in failed", `:121` "Unauthorized", JSON bodies, `Unable to resolve host`). Sync runs inside sign-in (`LoginScreen.kt:100`), so a sync error is reported as a login error while the session exists. The e-mail is saved before sign-in (`LoginScreen.kt:96-97`) and Settings derives "Connecté en tant que …" from that stored e-mail (`SettingsScreen.kt:162-166`), so a failed attempt shows a connected account and a "Se déconnecter" button.
- Proposed: map failures to four French messages with a fix (address unreachable / not an instance / wrong e-mail or password / signed in but sync failed, retry). Save the e-mail only after `me()` succeeds. Status comes from the session, not from the stored e-mail.

### AND-06. No first run; the role is explained by negation — Medium
- Screen: `home`, first launch
- Element: role section
- Principle: value before setup, ask only what the first task needs (AF, onboarding; M, onboarding); plain words (NN2)
- Current: first launch lands on an error-coloured "Protection inactive" card, then "Ce n'est pas une autorisation d'application. C'est un rôle système (Applications par défaut → Filtrage d'appels / Identification et indésirables)…" (`HomeScreen.kt:271-275`), then two buttons. `DESIGN.md:110` lists this onboarding as missing.
- Proposed: two first-run steps: what the app does (one sentence, the shield), then "Activer le filtrage" which opens the system role dialog, then Home. The fallback "Applications par défaut" appears only if the request is refused.

### AND-07. One chip component does four jobs, with two selected styles — Medium
- Screen: `rules`
- Element: `FilterChip` (tabs, Correspondance, Effet, Durée)
- Principle: same look means same function (L, similarity); segmented buttons or tabs for single choice and view switching, filter chips for filtering (M3, components)
- Current: view switch "Liste FR / Personnelles", match type, effect and duration all use `FilterChip`; duration selects with `primaryContainer` (`TtlChipRow.kt:29-32`), the others with the default secondary container. PRD-41's canonical table says to drop "a second chip style".
- Proposed: primary tabs for the two lists, a segmented button for Effet (Bloquer / Autoriser) and for match type, chips for duration only.

### AND-08. The add form sits above the list, permanently — Medium
- Screen: `rules`, tab Personnelles
- Element: page order
- Principle: de-emphasise secondary content (RUI, hierarchy); users scan for their content first (K, scanning)
- Current: country, digits, match type, effect, duration and the button fill the first screen; existing rules start below the fold (`RulesScreen.kt:162-301`). PRD-41 keeps a separate rule form ("Back, number field, label, TTL, save"); the inline form has no label field.
- Proposed: list first, "Ajouter une règle" as an extended FAB opening a full-screen form.

### AND-09. Rule form wording and input types — Medium
- Screen: `rules` form · `home` simulator · `settings` · `login`
- Element: text fields
- Principle: visible label plus supporting text, correct input types (M3, components: text fields; AF, defaults and memory); user vocabulary (NN2)
- Current: "Indicatif" above a field labelled "Pays"; label used as example ("Chiffres locaux (ex. 783 ou 0783)", "Numéro fictif (ex. +33783123456 ou 0783123456)"), which truncates as a floating label *to confirm on capture*; "Correspondance : Préfixe / Exact" is matcher vocabulary. No field sets a keyboard type (no `KeyboardOptions` anywhere): digits, URL, e-mail and password all open the text keyboard with autocorrect. The password has no show / hide. The add button is disabled under two digits with no reason shown.
- Proposed: labels "Pays", "Numéro ou début de numéro", supporting text "Ex. 0783 bloque tous les numéros qui commencent ainsi"; choice "Tous les numéros commençant par… / Ce numéro exact"; phone, URI, e-mail and password keyboards; password visibility toggle.

### AND-10. Temporary rules have no lifecycle in the UI — Medium
- Screen: `rules` rows
- Element: rule row
- Principle: design for goals (AF, goals); accelerators for frequent actions (NN7)
- Current: a row can be toggled or deleted. The API offers `renew` and `make-permanent` (`server/api/rules/[id]/renew.post.ts`, `make-permanent.post.ts`); the app calls neither. Expiry is a raw instant in a grey subtitle.
- Proposed: row shows "Expire dans 3 jours"; overflow menu: Prolonger, Rendre permanente, Supprimer.

### AND-11. Switches are not tied to their label — Medium
- Screen: `rules` rows · `settings` rows
- Element: `RuleToggleRow`, `PrefSwitch`
- Principle: touch target and merged semantics for a list item with a trailing control (M3, foundations: accessibility); big targets for frequent actions (L, Fitts)
- Current: only the switch is interactive (`RulesScreen.kt:367`, `SettingsScreen.kt:220`); the title and subtitle are separate nodes. A screen reader announces a bare switch, and the tappable area is the thumb track.
- Proposed: the whole row is `toggleable(role = Switch)`; the switch itself takes `onCheckedChange = null`.

### AND-12. Stats shows device numbers under "Personnel" and "Instance" — Medium
- Screen: `stats`, scopes personal / instance, loading and error
- Element: scope chips, tiles, chart
- Principle: visibility of system status (NN1); the screen must match the model it claims (N, conceptual models); prevent the error before reporting it (N, constraints)
- Current: while the request runs, when it fails, or when no instance is set, the tiles fall back to the local journal (`StatsScreen.kt:130-137`) under a selected "Instance" chip, with no loading state. When remote data arrives only the two tiles and the prefixes change; the bar chart and the activity list stay device-local. The error is the raw exception text (`:127`, `:152-154`).
- Proposed: without a session, the two remote scopes are disabled with "Connectez une instance pour voir ces chiffres". With a session: skeleton while loading, and sections that are device-only carry that label or hide.

### AND-13. Settings has no groups and two primary buttons — Medium
- Screen: `settings`
- Element: instance block
- Principle: common region and proximity (L); primary solid, secondary outlined, tertiary text (RUI, hierarchy; M3, button hierarchy); excise (AF)
- Current: three switches, then with the same spacing a paragraph, a field, a status line, "Enregistrer l'URL" (filled), "Se connecter à l'instance" (outlined), "Se déconnecter" (filled) (`SettingsScreen.kt:150-200`). The address is typed here and again on the login screen.
- Proposed: sections "Filtrage", "Notifications", "Instance", "À propos". The Instance section is one row: not connected → "Connecter une instance" (opens login, which owns the address); connected → e-mail, address, "Se déconnecter" as a text button.

### AND-14. "Contacts uniquement" gives no feedback on refusal and is invisible on Home — Medium
- Screen: `settings` switch · `home` card
- Element: contacts-only mode
- Principle: feedback for every action (N, feedback); visibility of system status (NN1)
- Current: when the contacts permission is refused the switch stays off with no message (`SettingsScreen.kt:49-56`). When the mode is on, every non-contact is rejected, yet the Home card still says only "Protection active · Rejet silencieux".
- Proposed: on refusal, a snackbar with "Ouvrir les réglages". Home card names the mode ("Contacts uniquement : les numéros inconnus sont rejetés").

### AND-15. SMS access is requested without a reason, for a best-effort feature — Medium
- Screen: `home`, "SMS (facultatif)"
- Element: "Autoriser le filtrage SMS"
- Principle: explain why you ask for sensitive data, next to the request (M, forms and validation); ask only what is needed now (AF, forms)
- Current: two buttons request `RECEIVE_SMS` and `READ_SMS` (`HomeScreen.kt:62-65`, `400-414`). The only explanation is "filtre au mieux". The receiver's own comment says the filter is unreliable on modern Android (`sms/SmsFilterReceiver.kt:13-17`). PRD-28 puts SMS changes out of scope, so this is a copy and placement finding only.
- Proposed: move to Settings as one switch, "Filtrer aussi les SMS (expérimental)", with supporting text stating what is read, that nothing leaves the phone, and that it may not work on this device.

### AND-16. The journal shows a time without a day — Medium
- Screen: `home`, `stats`
- Element: `ActivityRow` time
- Principle: match the real world (NN2); emit clean output (L, Postel)
- Current: `formatActivityTime` prints `HH:mm` (`ActivityRow.kt:25-29`) for a list that spans up to 100 entries over days. Numbers print as stored (`+33783123456`), without grouping or tabular figures (`DESIGN.md:61`).
- Proposed: group rows by day ("Aujourd'hui", "Hier", "lun. 14 déc."), format numbers "+33 7 83 12 34 56", tabular figures.

### AND-17. The blocked-call notification is not silent — Medium
- Screen: system notification
- Element: channel and icon
- Principle: tone fits the moment (M, tone and voice); the system should behave as its model says (N, conceptual models)
- Current: the channel is `IMPORTANCE_DEFAULT` (`BlockedCallNotifier.kt:21`), which plays a sound, while the setting promises "L'appel reste rejeté en silence". The icon is the system alert triangle (`:26`); tapping does nothing (no content intent).
- Proposed: `IMPORTANCE_LOW`, the app's shield glyph, tap opens the journal entry.

### AND-18. Bottom-bar taps stack destinations — Medium
- Screen: shell
- Element: `NavigationBarItem` click
- Principle: platform navigation pattern (M3, components: navigation bar); users expect the convention (L, Jakob); clear exits (NN3)
- Current: `nav.navigate(tab.route) { launchSingleTop = true }` (`NmccNav.kt:61`) with no `popUpTo`, so Back replays every tab visited before leaving the app.
- Proposed: `popUpTo(startDestination) { saveState = true }`, `restoreState = true`.

### AND-19. Empty "Dernier appel filtré" is printed as an alarm — Low
- Screen: `home`, journal empty
- Element: empty-state text
- Principle: an empty state says what will live here, without blame (M, empty states)
- Current: rose `statusBlocked` text: "Aucun pour l'instant. Si cela reste vide après un appel, Android n'a pas appelé cette application — le rôle n'est pas actif." (`HomeScreen.kt:301-306`), shown to every new user.
- Proposed: neutral "Aucun appel filtré pour l'instant." The diagnostic belongs to the test tool in Settings.

### AND-20. Delete sits next to the switch and asks for confirmation — Low
- Screen: `rules`
- Element: delete icon, dialog
- Principle: keep destructive targets away from frequent ones (L, Fitts); undo over confirmation for reversible actions (AF, undo)
- Current: the error-tinted delete icon sits 8 dp from the switch on every row (`RulesScreen.kt:355-367`); deletion asks for confirmation although a rule is re-creatable. The dialog itself is correct (names the pattern, "Supprimer" / "Annuler").
- Proposed: delete moves into the row's overflow menu, with a snackbar "Règle supprimée · Annuler".

### AND-21. Empty and loading states point elsewhere or flash — Low
- Screen: `rules`, `stats`, `home`
- Element: empty texts
- Principle: an empty state offers the next action here (M, empty states; RUI, finishing touches); never show a wrong blank while loading (NN1)
- Current: "Liste vide — actualisez depuis Accueil" (`RulesScreen.kt:331`); "Aucun préfixe"; a fresh Stats page is two zeros and seven 2 dp bars; lists and the "(0)" list count render empty before data loads (`HomeScreen.kt:87`, `RulesScreen.kt:66-67`).
- Proposed: one empty-state component (icon, one sentence, one action); hold the previous value or a placeholder until loaded.

### AND-22. Stats uses a progress indicator as a bar chart — Low
- Screen: `stats`, "Top des préfixes"
- Element: `LinearProgressIndicator`
- Principle: progress indicators express an ongoing process (M3, components: progress indicators)
- Current: prefix share is drawn with `LinearProgressIndicator` (`StatsScreen.kt:218-221`); assistive tech announces progress percentages.
- Proposed: a plain proportional bar with the count as text.

### AND-23. Login has no visible way back and a full-size spinner — Low
- Screen: `login`
- Element: page chrome, button busy state
- Principle: clear exits (NN3); state feedback that keeps the control readable (N, feedback)
- Current: no top bar or "Plus tard" link; only system Back leaves. Loading swaps the label for a default 40 dp `CircularProgressIndicator` inside a disabled button (`LoginScreen.kt:114`) *to confirm on capture*.
- Proposed: top app bar with back; busy state = small indicator + "Connexion…".

### AND-24. Nav icons repeat their label for screen readers — Low
- Screen: shell
- Element: `Icon(contentDescription = tab.label)`
- Principle: decorative icons next to a visible label carry no description (M3, foundations: accessibility)
- Current: `NmccNav.kt:62` sets the description to the label that is also rendered as text.
- Proposed: `contentDescription = null`.

### AND-25. No About / attribution screen — Low
- Screen: `settings`
- Element: missing section
- Principle: help and documentation in context (NN10)
- Current: no version, licence, source link, privacy summary, or list attribution. `NOTICE` records an attribution duty for the ARCEP-derived list; whether the app must display it is for the maintainer to check.
- Proposed: "À propos" section: version, AGPL-3.0, source, "Liste dérivée des données ARCEP", what is sent to the instance.

Taste / platform notes (no book principle, not rated): the launcher glyph reads as a clock, not a shield, and is a plain vector rather than an adaptive icon; "Statistiques" and "Paramètres" are long bar labels at large font scale *to confirm on capture*.

Verdict **ok**: delete dialog copy; `Protection active / inactive` card semantics (error container when inactive); "Sera enregistré : …" preview under the digits field (good feed-forward, N); 48 dp delete target; four bar destinations (M3: 3–5); auto-redirect on an existing session; French copy throughout (PRD-31 goal met).

---

### Admin

### ADM-01. Primary button label is near-invisible — Blocker (computed, confirm on first capture)
- Screen: `/login`, `/proposals`, `/invites`, and site `/` ("Copier")
- Element: `FilledButton`
- Principle: check contrast (RUI, working with color); keep contrast to the role pairs (M3, styles: color roles)
- Current: `FilledButton.vue:15` pairs `bg-system-primary-container` with `text-system-on-primary`. On web `primary-container` is generated tone 90 and `on-primary` is tone 100: white on light mint, about **1.3:1** (WCAG AA asks 4.5:1). The component was written for the Stitch snapshot, where that container is dark (X-02). "Se connecter", "Approuver", "Créer une invitation", "Actualiser" and "Copier" are all affected.
- Proposed: `bg-system-primary text-system-on-primary` (about 6.5:1), and add a kit test that asserts role pairs, not class names.

### ADM-02. Approve is one click, instance-wide, with no undo — High
- Screen: `/proposals`
- Element: "Approuver" / "Rejeter"
- Principle: error prevention (NN5); undo over confirmation, confirm what cannot be undone (AF, undo); make the wrong action hard (N, constraints); confirmations name the result (M, confirmations)
- Current: approve posts at once (`proposals.vue:56-63`) and silently adds the pattern to the shared list every member's phone enforces by silent reject. Admin has no page to remove a shared entry. Reject, which changes nothing for members, is the one behind `window.confirm` (`:57`). Nothing warns about breadth: `+336` would be approved like `+33162`.
- Proposed: approve opens a dialog naming the effect ("Bloquer +33162… pour tous les membres ?", confirm button "Approuver et bloquer"), with a warning when the prefix is short; after it, a toast with "Annuler" and a "Liste partagée" page where an entry can be removed. Reject becomes one click with undo.

### ADM-03. The moderator decides without evidence — High
- Screen: `/proposals`, list
- Element: proposal row
- Principle: recognition rather than recall (NN6); every screen maps to a user goal (AF, goals)
- Current: a row shows the pattern, the raw match type and a date (`proposals.vue:117-124`). `proposedBy` is fetched and not displayed. Nothing says who proposed it, how many members did, or how many recent events match.
- Proposed: row shows proposer (e-mail), "N appels correspondants sur 30 j" from existing aggregates, the match type in words, and the breadth warning of ADM-02. The numbers need an API field: scope it at intake.

### ADM-04. "Membres" manages no members and loses the invitation — High
- Screen: `/invites`
- Element: page content, created panel
- Principle: names match what the page does (NN4; K, navigation); visibility of system status (NN1); user control and freedom (NN3)
- Current: the nav says "Membres"; the page only mints a token. No member list, no pending invitations, no revoke. The token is shown once, in a `<label>` around a `<code>` (`invites.vue:124-127`), with no copy button and no instruction; leaving the page loses it. "E-mail (optionnel)" suggests an e-mail is sent; none is.
- Proposed: page "Membres et invitations": members table (e-mail, role, joined), invitations table (recipient, expires, state, Copier le lien, Révoquer), form with supporting text "Aucun e-mail n'est envoyé : transmettez le lien vous-même." Lists need API endpoints: scope at intake.

### ADM-05. Field borders are below non-text contrast — Medium (computed)
- Screen: `/login`, `/invites`, site `/`
- Element: `OutlinedField`
- Principle: check contrast (RUI, working with color); outlined text field uses the `outline` role (M3, components: text fields)
- Current: border `outline-variant` (tone 80) on `surface` (tone 98), about 1.6:1; fill `surface-container-low` is one step from the page. The field is hard to locate. No supporting-text or error slot: errors print as a paragraph between the fields and the button, not tied to a field.
- Proposed: border `outline` (about 4.3:1), 2 px `primary` on focus, `supportingText` and `error` props with `aria-describedby` / `aria-invalid`.

### ADM-06. Reveal on a list that moves every five seconds — Medium
- Screen: `/events`
- Element: "Révéler" and its confirmation
- Principle: prevent slips (N, human error); keep targets stable (L, Fitts); user control (NN3); confirmations name the object (M, confirmations)
- Current: the feed re-renders every 5 s (`events.vue:81-86`), shifting rows under the pointer. The `window.confirm` text names no event (`:48`). Every row carries the same link label. Once shown, a number cannot be hidden again. ADR-010 calls reveal a privileged read; the page does not say whether it is recorded (the endpoint records nothing, `reveal.post.ts:11-29`).
- Proposed: new rows wait behind "3 nouveaux événements · Afficher"; "Révéler le numéro" opens a dialog naming member, time and prefix; revealed value gets "Masquer". Whether reveals are logged is a product decision (part 4).

### ADM-07. Event rows lead with the least useful value — Medium
- Screen: `/events`
- Element: `EventRow` + meta line
- Principle: size, weight and colour carry importance (RUI, hierarchy); same look means same thing, different look means different (L, similarity)
- Current: the bold title is a truncated hash (`events.vue:130`); the readable prefix is grey secondary text; the member is a UUID. "Filtré", "Bloqué" and "Autorisé" share one pill colour although `status-blocked / allowed / watch` tokens exist.
- Proposed: a table: time · member · prefix · status pill (colour + word) · hash (short, muted, copy) · action.

### ADM-08. Overview: ten equal tiles, the actionable one included — Medium
- Screen: `/`
- Element: tile grids, "Examiner la file"
- Principle: de-emphasise secondary content (RUI, hierarchy); chunk information (L, Miller; L, proximity); controls sit with what they affect (N, mapping)
- Current: four funnel tiles and six window tiles, same size, no headings (`index.vue:102-118`). "Propositions en attente" looks like "Rejetées". The link to the queue is a text link after all tiles. At two columns the 7 j / 30 j rows interleave. "Volume d'événements" states no period.
- Proposed: a queue card first ("3 propositions en attente · Examiner"), then one small table "Appels" with rows Analysés / Bloqués / Autorisés and columns 7 j / 30 j, and a "mis à jour à 14:02:05" line.

### ADM-09. Native confirm dialogs — Medium
- Screen: `/proposals`, `/events`
- Element: `window.confirm`
- Principle: the confirm button repeats the verb, not "OK" (M, confirmations); consistency (NN4)
- Current: two browser dialogs with OK / Annuler, outside the design system.
- Proposed: a kit `Dialog` on Reka UI. PRD-31 defers Reka "until a dialog, menu, or tabs primitive is required": that condition is now met.

### ADM-10. A failed poll blanks the overview — Low
- Screen: `/`, error after data
- Element: error branch
- Principle: visibility of system status without losing context (NN1); consistency (NN4)
- Current: `v-if="error"` replaces all tiles (`index.vue:94-101`) until the next successful poll; `/events` keeps its list on the same failure.
- Proposed: keep the last data, show a stale banner with the last update time.

### ADM-11. Button states and hierarchy in the queue — Low
- Screen: `/proposals`
- Element: "Actualiser", `FilledButton`
- Principle: one primary per view (RUI, hierarchy); state feedback for hover, pressed, busy (N, feedback)
- Current: "Actualiser" is a filled primary beside per-row filled "Approuver"; this page alone does not poll. `FilledButton` has no hover, pressed or busy style; the hand-rolled "Rejeter" is about 36 px tall next to a 48 px "Approuver". The pattern is printed in primary colour and reads as a link.
- Proposed: refresh becomes a text button or the page polls like the others; button variants in the kit (part 3).

### ADM-12. Pages share one title; no error page — Low
- Screen: all admin pages
- Element: document title, 404
- Principle: the user always knows what page this is (K, navigation; NN1)
- Current: every page is titled "nomorecallcenter admin" (`modules/admin/nuxt.config.ts:27`); unknown routes fall to Nuxt's default English error page.
- Proposed: `useHead({ title: 'Modération · nomorecallcenter' })` per page; a French `error.vue`.

### ADM-13. Small targets below `md` — Low
- Screen: shell on phones
- Element: nav links, "Menu", "Déconnexion", "Révéler"
- Principle: touch targets of at least 48 dp (M3, foundations: accessibility; L, Fitts)
- Current: `px-md py-sm text-sm` gives about 36 px rows; "Révéler" is a text-height link *to confirm on capture*.
- Proposed: 44 px minimum height on touch widths.

### ADM-14. No filters or history — Low
- Screen: `/events`, `/proposals`
- Element: list controls
- Principle: flexibility and efficiency for expert users (NN7); dense, long-use screens for a sovereign posture (AF, posture)
- Current: the feed is the last 40 events, unfiltered; approved and rejected proposals are counted on the overview and visible nowhere.
- Proposed: filter by status and member on events; "En attente / Traitées" tabs on moderation.

Verdict **ok**: skip link, `aria-current`, `aria-expanded` on the mobile menu; visible labels above fields with correct `type` / `autocomplete`; errors use `role="alert"` and receive focus; login copy ("Un compte administrateur est requis."); polling is announced in a polite live region; the reject button is visually distinct from approve.

---

### Public site

### SITE-01. The landing does not say what the product does or how to get it — High
- Screen: `/`
- Element: hero copy and CTAs
- Principle: the home page answers "what is this, what can I do here" (K, the homepage); design for the visitor's goal (AF, goals and personas)
- Current: the sub-heading describes the stack ("Un client Android et un serveur Postgres que vous hébergez", `app.vue:92-94`). Blocking cold calls is never stated; it is implied by the mock row "Démarchage". There is no download: both CTAs open GitHub markdown ("Héberger", "Notes F-Droid"). This page is also the root of every instance, where the usual visitor is an invited member who needs the app, the address and a way to redeem the invitation (X-01).
- Proposed: hero "Les démarcheurs n'atteignent plus votre téléphone." + one sentence on how (Android filters calls from known call-centre ranges; your instance shares the list). Primary CTA "Obtenir l'application", secondary "Héberger une instance". Sections: how it works (3 steps for a member), privacy (what the server sees: prefix and hash; what an admin can reveal), self-host. See part 4.

### SITE-02. CTA labels and duplication — Medium
- Screen: `/`
- Element: header nav, hero buttons
- Principle: a button is a verb plus object naming the outcome (M, buttons and labels); drop what competes without adding (NN8)
- Current: the same two links appear in the header and 200 px lower in the hero (`app.vue:71-83`, `95-107`). "Héberger" has no object; "Notes F-Droid" is a document name.
- Proposed: header: wordmark + "Documentation" + "Code source". Hero: the two CTAs of SITE-01.

### SITE-03. The instance address is an editable field named differently from the app — Medium
- Screen: `/`, "Adresse de l'instance"
- Element: `OutlinedField` + "Copier"
- Principle: the control shows what can be done (N, affordances and signifiers); same term everywhere (NN4)
- Current: a value to copy is an editable input (`app.vue:162-169`) labelled "URL de l'API"; the app asks for "URL de l'instance". The copy button has the ADM-01 contrast.
- Proposed: a read-only copy field (kit `CopyField`) labelled "Adresse de l'instance", button "Copier l'adresse", success "Adresse copiée".

### SITE-04. Steps mix two audiences — Medium
- Screen: `/`, "Mise en route"
- Element: three step cards
- Principle: plain language, one reader at a time (M, plain language; AF, personas); omit needless words (K)
- Current: steps 1–2 address the operator, step 3 the member, with "L'accueil indique la protection seulement quand le rôle de filtrage d'appels est accordé." Step titles are in primary colour and read as links (N, signifiers).
- Proposed: member steps on the landing (Installer · Saisir l'adresse et l'invitation · Activer le filtrage); operator steps on the self-host section.

### SITE-05. Decorative stat tiles — Low
- Screen: `/`
- Element: `StatTile` "Serveur : Postgres", "Accès : Invitation"
- Principle: aesthetic and minimalist design (NN8); no happy talk (K, omitting words)
- Current: a statistics component carries two labels that are not statistics; "Postgres" means nothing to a member.
- Proposed: remove; the privacy section carries the trust message.

### SITE-06. Footer lacks source, attribution and privacy pointers — Low
- Screen: `/`
- Element: footer
- Principle: help and documentation (NN10)
- Current: one link, "AGPL-3.0". No source link, no list attribution (`NOTICE`), no privacy note.
- Proposed: "Code source · AGPL-3.0 · Données ARCEP · Confidentialité".

Verdict **ok**: skip link; heading order; tagline matches `DESIGN.md` essence; masked number in the mock; copy feedback with live region and a manual fallback; no Stitch myth in the copy (PRD-41 metric met).

---

## Part 3 — Design-system assessment

### 3.1 Tokens

| Topic | State | Evidence |
| ----- | ----- | -------- |
| Source of truth | **Forked.** The checked-in `light` block feeds Android by hand-copy; the web ignores it and regenerates from the seed. The file says `"scheme": "tonalSpot"` but its `primary` / `primaryContainer` values are not tonal-spot tones. | `design/tokens/md3-colors.json:4-39`, `unocss/m3.ts:68-87`, `ui/theme/Color.kt` |
| Role pairs | Android snapshot pairs pass AA with no margin: `onPrimaryContainer` on `primaryContainer` ≈ 4.5:1, `onSecondaryContainer` on `secondaryContainer` ≈ 4.6:1 (the 11 sp status pill). Web pairs are sound except where a component mixes pairs (ADM-01). | computed |
| Emphasis levels | In the snapshot `primary` (≈ tone 27) and `primaryContainer` (≈ tone 38) are both dark: filled and tonal emphasis collapse into one level. | `Color.kt:9-11` |
| Status colours | Three lone hexes, text-only use, no `on-` / container pair, `statusWatch` absent on Android, unused in `EventRow` and `ActivityRow` where status is shown. | `md3-colors.json:40-44`, `EventRow.vue:31`, `ActivityRow.kt:69-77` |
| Two web namespaces | Static palette (`text-primary`, `bg-primary`, `text-error`) and role variables (`*-system-*`) are mixed in one template; only the second can follow a theme. | `login.vue:62,88`, `app.vue:30-31` |
| Dark scheme | Generated on web, never applied; absent on Android (X-05). | `preset.ts:41` |
| Type | No type tokens. Web uses ad-hoc `text-xs … text-5xl` with `font-bold` in admin and `font-medium` on the site for the same heading level. `DESIGN.md:59` asks for MD3 type roles. Android uses Compose defaults (fine). | pages |
| Shape | Web `rounded-lg` = 16 px on cards, fields and nav items; Compose defaults are 12 dp cards, 4 dp fields. `radius` tokens are not consumed by Android. | `md3-colors.json:45-52` |
| Spacing | 4 / 8 / 16 / 24 / 32 on web via tokens; Android uses literals 8 / 12 / 16 / 24. Compatible, not shared. | — |
| Raw hex | Kit test forbids hex in components (good). `theme-color` is a literal from the snapshot surface. | `visual-kit.test.ts:27-30`, `shared/nuxt.config.ts:32` |

Design-system note (no book principle; brand rule `DESIGN.md:9` "privacy-first"): `presetWebFonts({ provider: 'google' })` and the `preconnect` links make every admin and landing visit call Google Fonts (`uno.config.ts:13-19`, `shared/nuxt.config.ts:34-37`). A LAN-only instance gets fallback fonts; a public one leaks visitor IPs to a third party. Self-host the two font files.

### 3.2 MD3 usage

**Android** — component choice is mostly stock Compose Material 3 and correct: `NavigationBar`, `Card`, `OutlinedTextField`, `AlertDialog`, `Switch`, `ExposedDropdownMenuBox`. Gaps against M3: no top app bar, no snackbar host, no list items (rows are hand-built, AND-11), filter chips standing in for tabs and segmented buttons (AND-07), a progress indicator as a chart (AND-22), no dark or dynamic colour, back-stack behaviour (AND-18), no window-size adaptation (acceptable for a phone utility).

**Web** — MD3 is present as colour roles only. The seven components are MD3-shaped but have one variant each, no state layers, and three of the seven patterns pages need are hand-rolled in place (destructive button in `proposals.vue:133-140`, link-buttons in `app.vue:29-32`, status pills inside `EventRow` and `ProtectionCard`). There is no dialog, toast, table, tabs, empty state, page header or nav item component. Reka UI and Histoire are named in ADR-009 and not installed. Mobile-sized MD3 controls (48 px pill buttons, card rows) are used for an admin console whose posture is dense and long-use (AF, posture).

### 3.3 Consistency Android vs web

| Element | Android | Web | Verdict |
| ------- | ------- | --- | ------- |
| `primary` | `#004A3C` | tone 40 ≈ `#226958` | differs (X-02) |
| `primaryContainer` | dark pine, light text | light mint, dark text | differs (X-02) |
| Protection card | icon + title + plain subtitle, error container when inactive | icon badge + title + pill, active only | two designs; web has no inactive state |
| Activity / event row | 12 dp surface, no border | 16 px radius, 1 px border | close, not equal |
| Status pill | secondary container, "Rejeté" | secondary container, "Bloqué" / "Filtré" / "Silencieux" | same colour, different words (X-03) |
| TTL chips | `FilterChip`, primary container | custom radio group, primary container | aligned in intent; web copy unused |
| Effect chips | neutral chips | coloured text (blocked / allowed) | differs |
| Primary button | `Button` = primary / on-primary | primary-container / on-primary | differs, web broken (ADM-01) |
| Icons | Material Icons Filled | two inline SVG paths, no set | web has no icon system |
| Font | Roboto (system) | Roboto Flex + Roboto Mono (Google CDN) | aligned family |
| Radius | Compose defaults (4 / 12 / full) | 16 px almost everywhere | differs |
| Language | French | French (server messages English) | aligned, see X-04 |

### 3.4 Recommendation — one direction: "MD3 foundation, two expressions"

Keep Material 3. It is the native language of the Android app (L, Jakob; ADR-003) and ADR-009's reasons still hold. Replacing it would not fix any finding above: the defects are a forked token pipeline, a thin web kit, and flows — not the choice of system. What changes is **where MD3 applies as components and where only as tokens**.

1. **One generated token source.** `SchemeTonalSpot` from seed `#1A6352` — the variant `md3-colors.json` and ADR-009 already name — becomes the only producer of light *and* dark roles. The Stitch snapshot values are retired. A small script writes the JSON, the web CSS variables and `Color.kt` (ADR-009 decision 4, never built). Reasons to prefer the generated scheme over the snapshot: standard role semantics (light containers in light theme), a matching dark scheme for free, comfortable contrast on every pair, and two distinct emphasis levels. The deep-pine brand moment is kept by using **`primary`** (not `primaryContainer`) for the active protection card and filled buttons. Consequence to accept: PRD-31's "primary `#004a3c`" becomes "primary generated from seed `#1A6352`", and Android's colours shift slightly lighter.
2. **Status as full roles.** `blocked`, `allowed`, `watch` each get colour, on-colour, container, on-container (MD3 custom-colour harmonisation against the seed), used by one `StatusPill` on both platforms, always with the word.
3. **Android expression: stock Material 3.** Compose M3 components and default shapes, generated light + dark schemes, no custom widgets where a stock one exists (list items, segmented buttons, tabs, snackbar, top app bar, bottom sheet).
4. **Web expression: "calm console".** Same roles, web-native density: controls 36–40 px high with 8 px radius, cards 12 px, pills only for chips and status; body 14 / 20 in admin and 16 / 24 on the site; tables for admin lists; MD3 type roles as Uno shortcuts (`text-title-lg`, `text-body-md`, …); Roboto Flex and Roboto Mono self-hosted; tabular figures for numbers and hashes; `system-*` roles only in templates.
5. **A kit sized to the product.** Web, on Reka UI primitives: Button (filled / tonal / outlined / text / danger, busy), Field (supporting and error text), CopyField, StatusPill, StatTile, EventRow, ProtectionCard (active / inactive / mode), Dialog, Toast with undo, Tabs, DataTable, EmptyState, PageHeader, NavItem. Android: ProtectionCard, JournalRow (+ action sheet), RuleRow (list item + whole-row switch + menu), SettingsSection, EmptyState. Web icons: the same Material Symbols glyphs as Android, inlined as SVG.
6. **One voice.** Glossary below, applied to all three surfaces and written into `DESIGN.md`.

| Concept | Term (FR) | Replaces |
| ------- | --------- | -------- |
| Product wordmark | nomorecallcenter | No More Call Center, NoMoreCallCenter |
| The feature / system role | Filtrage d'appels | rôle de filtrage, Call Screening |
| Rule effects (verbs) | Bloquer · Autoriser | — |
| Call outcome (states) | Bloqué · Autorisé | Rejeté, BLOQUÉ, Silencieux |
| Screened-call count | Analysés | Filtrés |
| How a block behaves (named once, on the card and in docs) | Rejet silencieux | — |
| Server address | Adresse de l'instance | URL de l'instance, URL de l'API |
| Moderated list | Liste partagée | Liste FR, liste globale |
| Bundled list | Liste ARCEP | Tranches officielles FR, préfixes NPV |
| Sign out | Se déconnecter | Déconnexion |

This direction amends, and does not supersede, ADR-009: decisions 1, 3, 5, 6 stand; decision 2 gains "generated output is canonical, snapshot retired"; decision 4 gets built; a new point records the web density profile. `DESIGN.md` §§ Seed & colors, Typography, Layout & shape, Components need the matching edits. Both are phase-2 outputs, after the prototypes are approved.

---

## Part 4 — Proposed phase-2 plan

Goal: static HTML prototypes under `design/prototypes/`, one page per screen, that show the part-3 direction and resolve the Blocker and High findings before any product code changes.

### Decisions needed before phase 2 starts

| # | Decision | Recommendation |
| - | -------- | -------------- |
| 1 | Canonical palette: generated tonal-spot or Stitch snapshot | Generated (part 3.4 point 1) |
| 2 | Where an invitation is redeemed (X-01) | A web page on the instance, linked from the admin and from the app login |
| 3 | In-app "propose to shared list": PRD-41 dropped it from the rule form, so the moderation queue has no in-product source | Bring it back as a journal-entry and rule-row action, block rules only |
| 4 | Web density profile and Reka UI install (PRD-31's trigger is met by ADM-09) | Accept both |
| 5 | Should an admin reveal be recorded and shown as such (ADM-06, ADR-010) | Yes; needs its own ADR note |

New screens (marked **new** below) are product decisions: prototypes may explore them, implementation goes through `cda-dev` intake with a PRD.

### Step 0 — Tokens (size S)

- Generate light + dark roles from the seed, print the real hex values, re-check every contrast figure of this report.
- `design/prototypes/assets/tokens.css` (roles, status roles, type scale, shape, spacing) and `assets/kit.css` (the part-3 component list as plain CSS classes).
- Capture the current UI once (`pnpm dev:design` → `design:capture`, `android:design:capture`) into `design/audit/` as the "before" set this audit could not produce.

### Step 1 — Prototype pages

Each page is self-contained HTML + the two shared stylesheets, French copy from the glossary, light and dark, and shows its states side by side or through a state switch. Android pages render inside a 412 × 915 frame; admin pages at 1440 and 375; the site at 375 / 768 / 1440.

| File | Screen | States to show | Findings addressed |
| ---- | ------ | -------------- | ------------------ |
| `index.html` | Hub: links, direction summary, theme toggle | — | — |
| `android/01-onboarding.html` | First run (**new**) | value · role request · role refused | AND-06 |
| `android/02-home.html` | Accueil | active · inactive · role unavailable · contacts-only · empty journal | AND-01, AND-14, AND-19 |
| `android/03-journal.html` | Historique + entry sheet (**new**) | grouped by day · entry actions · empty | AND-04, AND-16, AND-02 |
| `android/04-rules.html` | Règles | Personnelles · Liste partagée · empty · row menu · undo snackbar | AND-03, AND-07, AND-10, AND-11, AND-20 |
| `android/05-rule-form.html` | Ajouter / modifier une règle | empty · preview · validation error · saved | AND-08, AND-09 |
| `android/06-stats.html` | Statistiques | device · remote scopes disabled · loading · data · empty | AND-12, AND-21, AND-22 |
| `android/07-settings.html` | Paramètres | sections · permission refused · test tool · À propos | AND-13, AND-15, AND-25 |
| `android/08-instance.html` | Connexion à l'instance | idle · busy · four error messages · "J'ai une invitation" | AND-05, AND-23 |
| `android/09-system.html` | Notification + launcher icon | notification · adaptive icon | AND-17 |
| `admin/01-login.html` | Connexion | idle · busy · error | ADM-01, ADM-05 |
| `admin/02-overview.html` | Vue d'ensemble | data · stale · fresh instance | ADM-08, ADM-10 |
| `admin/03-moderation.html` | Modération | queue with evidence · approve dialog · undo toast · Traitées tab · empty | ADM-02, ADM-03, ADM-09, ADM-11 |
| `admin/04-members.html` | Membres et invitations | members · invitations · created (copy link) · revoke dialog | ADM-04, X-01 |
| `admin/05-events.html` | Événements | table · new-events banner · reveal dialog · revealed · filters | ADM-06, ADM-07, ADM-14 |
| `admin/06-shared-list.html` | Liste partagée (**new**) | entries · remove dialog | ADM-02 |
| `site/01-landing.html` | Project presentation website | hero · how it works · privacy · get the app · self-host · footer | SITE-01…06 |
| `site/02-join.html` | Rejoindre une instance (**new**) | form · invalid or expired invitation · success with next steps | X-01 |

Cross-cutting findings X-02…X-06 are resolved by step 0 and visible on every page.

### Step 2 — Review and hand-off

1. Run `cda-design-loop` on the prototypes (375 / 768 / 1440), fix Blocker and High, re-check the findings of this report against them.
2. Maintainer picks what ships. Record the direction: amend ADR-009, update `DESIGN.md`, add the glossary.
3. One PRD per surface through `cda-dev` intake (tokens + kit first, then Android, admin, site in parallel), each citing the finding ids it closes.

### Order and sizes

| Order | Work | Size | Depends on |
| ----- | ---- | ---- | ---------- |
| 1 | Decisions 1–5 | S | maintainer |
| 2 | Step 0 tokens, kit CSS, "before" captures | S | decision 1 |
| 3 | Android pages (9) | L | step 0 |
| 3 | Admin pages (6) | M | step 0 |
| 3 | Site pages (2) | M | step 0, decision 2 |
| 4 | Design loop + hand-off | S | all pages |

The three page sets can run as parallel workers once step 0 is merged.
