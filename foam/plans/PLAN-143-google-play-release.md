# PLAN-143 — First Google Play release

- **Status**: draft
- **PRD**: [[../prd/PRD-143-google-play-release|PRD-143]]
- **GitHub**: [#143](https://github.com/chatondearu/nomorecallcenter/issues/143)
- **Date**: 2026-12-24

## Summary

Make the app acceptable to Google Play (account deletion, API 36, a variant without SMS) and
write down what the Play Console asks for.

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

Slice 1 ships with this plan. Slices 2, 3 and 4 are independent, but 3 and 4 both edit
`android/app/build.gradle.kts`: merge 3 first. Slice 5 comes last.

## Slice 1 — ADR (#144)

- [x] ADR-017, amendment in ADR-008, indexes

## Slice 2 — Account deletion (#145)

Today there is no deletion or disable endpoint and `user.deleteUser` is not enabled
(`modules/app/server/lib/auth.ts`).

- [ ] Endpoint: session plus password; prefer Better Auth `user.deleteUser` over a new route
- [ ] Before delete: null `invites.invitee_email` for this user (`used_by_user_id` is only set
      to null by the FK); remove `auth.verifications` rows for the e-mail
- [ ] FKs already cascade sessions, accounts, `call_events`, `personal_rules`, `proposals`;
      `number_reveals` and `reviewed_by` are set to null
- [ ] `invites.created_by` cascades: deleting a second admin drops the invites they created.
      Accepted; say it in the confirmation for admins
- [ ] Refuse the only admin (open question 3), safe under concurrent requests
- [ ] Web page `/compte` in `modules/app`: sign in, confirm, delete
- [ ] Android: settings entry and confirmation; then clear cookies, e-mail and event queue
      (the sign-out path). Local rules and journal stay on the phone, and the dialog says so
- [ ] `doc/api.md`; acceptance check for the cascade and the last-admin refusal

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
- [ ] HTTPS only in `play` (open question 4), with a clear error for an `http://` server
- [ ] Check on the merged `play` manifest: no SMS permission, no SMS receiver
- [ ] Signed AAB command in `scripts/android-signing.mjs` (`bundlePlayRelease`); upload key per
      open question 5
- [ ] Rename tasks and output paths: `package.json` parity scripts, `scripts/android-signing.mjs`,
      CI workflows, `AGENTS.md`, `doc/android-release.md`, READMEs, `doc/local-development.md`

## Slice 5 — Play Console checklist (#148)

`doc/play-console.md`. Derive every answer from the merged code, not from this table.

- [ ] Data safety. Starting point (no analytics, ads or crash SDK):

| Data | Where it goes | Note |
| ---- | ------------- | ---- |
| E-mail, password | Sign-in to the chosen instance | Account is optional |
| Name | Web sign-up | Check what the form sends |
| Caller numbers, action, time | `POST /api/events` | Full number; contacts included when access is granted; events queued before sign-in are sent after it |
| Rules and proposals | `/api/rules`, `/api/proposals` | May contain numbers |
| IP address, user agent | Sessions table | Server side |
| Contacts | Read on device only | Not declared as collected; contact **calls** are reported as events |
| Deletion | In app and web (slice 2) | Events also expire after 90 days by default |

- [ ] Listing FR and EN: name (30), short (80), full (4000). The `play` texts do not mention SMS
- [ ] Graphics: icon 512×512, feature graphic 1024×500, 2 to 8 phone screenshots (4 or more at
      1080×1920 advised), from the `play` variant with fake numbers
- [ ] App access: demo instance URL, member account, steps in English (role request, a test
      call is not possible for a reviewer: show the journal and rules). Credentials stay out
      of the repo
- [ ] Content rating questionnaire, target audience (adults), no ads, category
- [ ] Privacy policy URL and in-app link (from the privacy work)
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

- [ ] Deletion: every user table checked, last-admin refusal
- [ ] Merged manifests of both variants
- [ ] `github` APK updates a 0.4.0 install and keeps the SMS filter

## Verification

- [ ] `pnpm run test`, `pnpm run typecheck`, `pnpm auth:acceptance`
- [ ] `nix develop -c pnpm ui:parity` for slices 2 to 4
