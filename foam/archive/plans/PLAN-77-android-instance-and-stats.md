# PLAN-77 — Android: instance sign-in and statistics

- **Status**: in review
- **PRD**: [[../../prd/PRD-75-android-screens|PRD-75]]
- **GitHub**: [#77](https://github.com/chatondearu/nomorecallcenter/issues/77)
- **Date**: 2026-12-22

## Summary

Third Android slice. Sign-in tells the member what went wrong and how to fix it, the connected status comes from the session, and people with an invitation are sent to the web page. Statistics show only the numbers of the selected scope.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../../decisions/ADR-005-auth-model\|ADR-005]] | Better Auth e-mail + password session; invite-only; no sign-up in the app |
| [[../../decisions/ADR-006-mvp-stats-surface\|ADR-006]] | Stats scopes: device, personal, instance; no new metric |
| [[../../decisions/ADR-003-android-client-stack\|ADR-003]] | Compose Material 3 |
| [[../../decisions/ADR-009-design-system\|ADR-009]] | Stock components, role colours |

## Scope

### In scope

Under `android/app/src/main/java/fr/chatondearu/nmcc/`:

- `ui/screens/LoginScreen.kt`, `ui/screens/StatsScreen.kt`
- `network/ApiClient.kt` (typed sign-in failures), `prefs/AppPrefs.kt` (when the e-mail is stored)
- `ui/screens/SettingsScreen.kt`: the Instance row reads the session state (small change)
- `design/android-routes.json`

### Out of scope

- Rules (#76), propose (#78), any server change, the `/rejoindre` page (#73)

## Technical approach

Reference: `design/prototypes/android/08-instance.html`, `06-stats.html`.

1. **Typed failures** (AND-05): `ApiClient.signIn` throws a sealed `SignInFailure`: `Unreachable` (`UnknownHostException`, connect / timeout), `NotAnInstance` (non-JSON body, 404 on the auth path, `/api/health` not answering as an instance), `BadCredentials` (401 / 403 from sign-in), `Other`. `LoginScreen` maps them to the four French messages of the prototype, the first two as the address field's error, the third on the password field. Remove the raw `e.message` line (`LoginScreen.kt:105` today).
2. **Order of effects**: sign in → `me()` → store the e-mail (`AppPrefs`) → close the screen → sync. A sync failure no longer fails sign-in: the screen closes and settings shows a snackbar "Connecté, mais la synchronisation a échoué · Réessayer" (fourth message). Today the e-mail is saved before sign-in (`LoginScreen.kt:96-97`).
3. **Session-derived status**: one function `isSignedIn()` = stored base URL + `hasSessionCookie(baseUrl)`; the settings Instance row and the stats scopes use it instead of the stored e-mail (`SettingsScreen.kt:162-166` today).
4. **Chrome** (AND-23): `TopAppBar` with back; button busy = 18 dp `CircularProgressIndicator` + "Connexion…", label still readable.
5. **Fields** (AND-09): `KeyboardType.Uri`, `Email`, `Password`, `autoCorrect = false`; password visibility toggle (`VisualTransformation`, icon button with a content description).
6. **Invitation** (X-01): text button "J'ai une invitation" → `ModalBottomSheet` explaining that the account is created on the instance's web page, a field for the link, "Ouvrir dans le navigateur" (`Intent.ACTION_VIEW`); accept only an `http(s)` URL whose path is `/rejoindre`; after return, the address field is prefilled with the link's origin.
7. **Stats** (AND-07, 12, 21, 22): `SingleChoiceSegmentedButtonRow` "Cet appareil / Mon compte / Instance". State per scope: `Disabled` (no session: the two remote options are disabled and a line says "Connectez une instance pour voir ces chiffres"), `Loading` (skeleton placeholders, never the device numbers; remove the fallback of `StatsScreen.kt:130-137`), `Data`, `Empty` (one `EmptyState`), `Error` (French sentence with "Réessayer"). The per-day chart and anything device-only render under "Cet appareil" only. Prefix shares: a `Box` bar with proportional width and the count as text, replacing `LinearProgressIndicator` (`StatsScreen.kt:218-221`). The recent-activity list leaves this screen (it is the journal).

## Tasks

- [x] Sealed sign-in failures in `ApiClient`; unit tests on the mapping
- [x] Login: messages on fields, order of effects, app bar, busy state, keyboards, password toggle
- [x] Session-derived status in settings and stats
- [x] "J'ai une invitation" sheet
- [x] Stats: segmented scopes, per-scope states, proportional bars, empty state
- [x] Glossary pass ("Adresse de l'instance", "Analysés", "Bloqués", "Autorisés")

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| "Not an instance" is hard to tell from "unreachable" | Probe `GET /api/health` first: no answer → unreachable; an answer that is not the health JSON → not an instance |
| A session cookie exists but is expired | `me()` failing with 401 clears the cookie and shows the not-connected state |
| Stats API shape differs between `me` and `instance` | Both go through `parseStats` already; keep one bundle type |

## Test plan

- [ ] Unit: exception → `SignInFailure` → message, for the four cases
- [ ] Unit: stats state reducer (no session, loading, data, empty, error) never yields device numbers under a remote scope
- [ ] Manual on emulator: wrong address, non-instance URL, wrong password, server stopped during sync; a failed attempt leaves settings on "Connecter une instance"; invitation link opens the browser
- [ ] TalkBack: prefix bars read as text with their count, not as progress

## Verification

- [ ] `cd android && ./gradlew :matcher:test :app:assembleDebug`
- [ ] `pnpm ui:parity` (#84) passes; the screens of this slice are registered in `design/parity.json`
- [ ] `pnpm auth:acceptance` and `pnpm stats:acceptance` still pass (no server change expected)
