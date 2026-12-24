# PLAN-143 — First Google Play release

- **Status**: draft
- **PRD**: [[../prd/PRD-143-google-play-release|PRD-143]]
- **GitHub**: [#143](https://github.com/chatondearu/nomorecallcenter/issues/143)
- **Date**: 2026-12-24

## Summary

Make the app acceptable to Google Play (account deletion, disclosure and consent, API 36, a
variant without SMS) and write down what the Play Console asks for.

Neo Matix runs no public server: an account exists only when a user connects the app to a
self-hosted instance. `nmcc.neomatix.ltd` is the maintainer's personal instance; reviewers get
a dedicated demo instance, never that one. The "J'ai une invitation" button stays in the
`play` build, so account deletion (in app and web) is in scope.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../decisions/ADR-017-google-play-distribution\|ADR-017]] | Two variants, one package id and key; SMS only in `github` |
| [[../decisions/ADR-005-auth-model\|ADR-005]] | Invite-only; no sign-up in the Android app |
| [[../decisions/ADR-010-caller-number-storage\|ADR-010]] | Events hold clear numbers: deletion removes them |
| [[../decisions/ADR-011-admin-reveal-is-recorded\|ADR-011]] | Reveal records outlive the account, user ids set to null |
| [[../decisions/ADR-013-ui-parity-gate\|ADR-013]] | New screens are registered in `design/parity.json` |
| [[../decisions/ADR-015-android-release-signing\|ADR-015]] | Same key; `pnpm android:release` stays the signed build |

## Order

Slice 1 ships with this plan. Slices 2, 2b, 3 and 4 are independent, but 3 and 4 both edit
`android/app/build.gradle.kts` (merge 3 first) and 2 and 2b both edit `SettingsScreen.kt`
(merge 2b first). Slice 5 comes last, after PR #149 (privacy policy).

## Slice 1 — ADR (#144)

- [x] ADR-017, amendment in ADR-008, indexes

## Slice 2 — Account deletion (#145)

Today there is no deletion or disable endpoint and `user.deleteUser` is not enabled
(`modules/app/server/lib/auth.ts`).

- [ ] Endpoint: Better Auth `user.deleteUser` (no new route)
- [ ] **Password required.** 1.6.9 verifies it only when sent, and otherwise accepts a session
      younger than `freshAge`: a `hooks.before` on `/delete-user` rejects a request without
      `password`. Test: fresh session without password is refused
- [ ] In `beforeDelete`, in this order: refuse an admin; null `invites.email` for this user
      (the FK only nulls `used_by_user_id`); remove `auth.verifications` rows for the e-mail
- [ ] FKs already cascade sessions, accounts, `call_events`, `personal_rules`, `proposals`;
      `number_reveals` and `reviewed_by` are set to null
- [ ] **Admin account: no self-deletion.** An instance has one admin (only the first account
      gets the role, nothing promotes another) and deleting it would reopen `/setup`. The
      admin deletes their data by erasing the instance: `doc/deployment.md` documents it
      (drop the database volume, `docker compose down -v`). App and `/compte` show an admin
      that instruction instead of the button. A second-admin path was rejected: more code
- [ ] Web page `/compte` in `modules/app`: sign in, confirm with password, delete
- [ ] **Web deletion URL for Play**: public static page `/account-deletion` on the published
      site (`https://nmcc.neomatix.ltd/account-deletion`), server-rendered, no sign-in, FR
      and EN like `/privacy`. It names the app (nomorecallcenter) and the developer (Neo Matix
      Limited), gives the steps (in the app, on `<instance>/compte`, or ask the instance
      operator; contact address of the privacy page), and lists what is deleted and what is kept
- [ ] **Retained after deletion**, said on that page and in the confirmation: reveal records
      (date, prefix, event id; no user id), approved shared-list entries (number or prefix, no
      user reference), and the operator's logs and backups for their own retention
- [ ] Android: settings entry and confirmation; then clear cookies, e-mail and event queue
      (the sign-out path). Local rules and journal stay on the phone, and the dialog says so
- [ ] `doc/api.md`; acceptance check for the cascade, the password and the admin refusal

## Slice 2b — Disclosure and consent (#151)

Play requires an in-app disclosure and affirmative consent before collection and before the
permission prompt. Today: `EventReporter` queues calls before any sign-in (200 at most) and
sends them after it; `SettingsScreen.kt` asks `READ_CONTACTS` with no disclosure. Same code in
both variants.

- [ ] Disclosure screen before the first sign-in: caller numbers (**including contacts** once
      contacts access is granted), action and time of each call, blocked SMS senders
      (`github` only), rules and proposals, e-mail and password; sent to the server the user
      typed, run by its operator, visible to its admin as ADR-011 describes; link to the
      privacy policy. Buttons "J'accepte" and "Refuser"; back or dismiss is a refusal
- [ ] Refusal: no sign-in, the app keeps filtering locally
- [ ] Nothing is queued without consent: drop the pre-sign-in queue, and delete an existing
      one on upgrade. A signed-in 0.4.0 user sees the disclosure at next launch; nothing is
      sent until accepted
- [ ] Consent cleared on sign-out (so a new instance asks again)
- [ ] Contacts disclosure right before the `READ_CONTACTS` prompt: what is read (the address
      book, on the phone, never uploaded), why, and that contacts' calls are reported when an
      instance is connected. Same two buttons; refusing leaves the switch off
- [ ] Onboarding, About and settings texts agree with this; FR wording, plain language
- [ ] `design/parity.json` and `ScreenCaptureTest` (ADR-013); tests: nothing queued or sent
      without consent

## Slice 3 — API 36 (#146)

Today: `compileSdk` and `targetSdk` 35, AGP 8.7.3, Gradle 8.9.

- [ ] SDK 36, with AGP and Gradle versions that support it (check the release notes)
- [ ] `flake.nix` platform and build tools; SDK packages in `.github/workflows/ui-parity.yml`
      and `android-signing.yml`
- [ ] Robolectric tests pin `sdk = [35]`: keep them unless the build fails
- [ ] Predictive back (only `OnboardingScreen` has a `BackHandler`) and edge-to-edge on an
      API 36 emulator; large screens ignore orientation and resize limits
- [ ] `zipalign -c -P 16 -v 4` on the release APK (`libandroidx.graphics.path.so` is native)

## Slice 4 — Play variant (#147)

- [ ] Flavor dimension with `github` (default) and `play`
- [ ] Move `SmsFilterReceiver`, its manifest entry and both SMS permissions to `src/github`
- [ ] SMS switch in `SettingsScreen.kt` and SMS wording in `AboutScreen.kt` hidden in `play`
- [ ] HTTPS only in `play` (open question 1), with a clear error for an `http://` server
- [ ] Check on the merged `play` manifest: no SMS permission, no SMS receiver
- [ ] Signed AAB command in `scripts/android-signing.mjs` (`bundlePlayRelease`), signed with a
      separate upload key kept in the same sops file
- [ ] Amend ADR-015: upload key for Play uploads only (its "two keys" rejection is revisited);
      the app signing key is unchanged; say how a lost upload key is reset in the console
- [ ] Rename tasks and output paths: `package.json` parity scripts, `scripts/android-signing.mjs`,
      CI workflows, `AGENTS.md`, `doc/android-release.md`, READMEs, `doc/local-development.md`

## Slice 5 — Play Console checklist (#148)

`doc/play-console.md`. Derive every answer from the merged code, not from this table.

- [ ] Data safety. Starting point (no analytics, ads or crash SDK):

| Data | Where it goes | Note |
| ---- | ------------- | ---- |
| E-mail, password | Sign-in to the chosen instance | Account is optional |
| Name | Web sign-up | Check what the form sends |
| Caller numbers, action, time | `POST /api/events` | Full number; contacts included when access is granted; only after consent (slice 2b) |
| Rules and proposals | `/api/rules`, `/api/proposals` | May contain numbers |
| IP address, user agent | Sessions table | Server side |
| Contacts | Read on device only | Not declared as collected; contact **calls** are reported as events |
| Deletion | In app and web (slice 2) | Events also expire after 90 days by default; retained data listed in slice 2 |

- [ ] Listing FR and EN: name (30), short (80), full (4000). The `play` texts do not mention SMS
- [ ] Graphics: icon 512×512, feature graphic 1024×500, 2 to 8 phone screenshots (4 or more at
      1080×1920 advised), from the `play` variant with fake numbers
- [ ] Data safety data-deletion questions: web URL
      `https://nmcc.neomatix.ltd/account-deletion`; check that it loads without error
- [ ] App access: dedicated demo instance URL (never `nmcc.neomatix.ltd`), member account, steps in English (role request, a test
      call is not possible for a reviewer: show the journal and rules). Credentials stay out
      of the repo
- [ ] Content rating questionnaire, target audience (adults), no ads, category
- [ ] Privacy policy URL and in-app link: delivered by PR #149 (`/privacy`, About screen
      link); must be merged and deployed first. Check it states the retained data of slice 2
- [ ] App content page, check each declaration the console shows: privacy policy, ads, sign-in
      details, target audience, content rating, data safety, sensitive permissions (none
      expected for `play`), and any other listed
      ([9859455](https://support.google.com/googleplay/android-developer/answer/9859455))
- [ ] Organization verification: D-U-N-S, legal name and address of the payments profile,
      official documents, verified developer e-mail and phone (shown publicly); check the
      website requirement
      ([10841920](https://support.google.com/googleplay/android-developer/answer/10841920))
- [ ] Contacts: no declaration while targeting 36; needed for 37
- [ ] Play App Signing: upload the ADR-015 key with PEPK; register the upload key; keystore
      stays in sops
- [ ] Package name registration (Android developer verification) under the organization
- [ ] Release tracks: internal test first; confirm in Console whether a closed test is asked

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| Reviewer cannot exercise call screening | Demo data and written steps |
| Rejection for the contacts or screening role | Listing and in-app text state the use |
| A Play install over a GitHub install drops the SMS filter | Say it in the listing docs and `doc/android-release.md` |

## Test plan

- [ ] Deletion: every user table checked, password required, admin refused
- [ ] No event queued or sent without consent
- [ ] Merged manifests of both variants
- [ ] `github` APK updates a 0.4.0 install and keeps the SMS filter

## Verification

- [ ] `pnpm run test`, `pnpm run typecheck`, `pnpm auth:acceptance`
- [ ] `nix develop -c pnpm ui:parity` for slices 2 to 4 (2b included)
