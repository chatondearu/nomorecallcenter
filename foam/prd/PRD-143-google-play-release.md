# PRD-143 — First Google Play release

- **Status**: approved (breakdown approved by the maintainer; open questions below)
- **GitHub**: [#143](https://github.com/chatondearu/nomorecallcenter/issues/143)
- **Date**: 2026-12-24
- **Tags**: #product #distribution #android

## Problem

The app is only on GitHub Releases: installing it needs unknown sources and manual updates.

## Goals

- [ ] First version published on Google Play by Neo Matix Limited
- [ ] The GitHub APK keeps working as today, SMS filter included
- [ ] A user can download their data and get their account and data deleted
- [ ] Nothing leaves the phone before the user has read what is sent and agreed

## Non-goals

- Privacy policy page and in-app link (PR #149; the release depends on it)
- F-Droid submission, iOS, a hosted public instance
- Play-only features (billing, ads, analytics, Play services)

## Requirements

### Functional

- [ ] `/compte` on every instance, opened by the app: JSON export (profile, rules, call
      history as number prefix, time and action only, per ADR-010; a full GDPR access request
      goes to the instance operator) and deletion with password; per instance `request` (default, processed by an
      admin within one month, pending state shown) or `immediate`; public deletion page naming
      the app and Neo Matix Limited (#145)
- [ ] In-app disclosure and consent before collection and before the contacts prompt; consent
      holds for one server URL (#151)
- [ ] `play` AAB without SMS permissions or SMS UI (#147)
- [ ] Play Console checklist: Data safety, listing FR+EN, screenshots, app access, content
      rating, Play App Signing (#148)

### Non-functional

- [ ] Target API 36, 16 KB page compatible (#146)

## Play policy facts (read 2026-12-24)

| Topic | Fact | Source |
| ----- | ---- | ------ |
| Account deletion | In-app path and web link when an account can be created in the app, or through a web flow the app sends to | [13327111](https://support.google.com/googleplay/android-developer/answer/13327111) |
| Disclosure | In-app, during normal use, before the consent and the runtime permission; affirmative action; leaving the screen is not consent | [10144311](https://support.google.com/googleplay/android-developer/answer/10144311), [11150561](https://support.google.com/googleplay/android-developer/answer/11150561) |
| Deletion requests | A request processed later (form, e-mail) is allowed, "within a reasonably quick period"; the in-app path may be a link to the web page; deactivation is not addressed there, but [10144311](https://support.google.com/googleplay/android-developer/answer/10144311) says freezing is not deletion | [13327111](https://support.google.com/googleplay/android-developer/answer/13327111) |
| Deletion page | Loads, names the app or developer as on the listing, usable without reinstalling; retention is disclosed | [13327111](https://support.google.com/googleplay/android-developer/answer/13327111) |
| Target API | New apps and updates target 36 since 2026-08-31 | [11926878](https://support.google.com/googleplay/android-developer/answer/11926878) |
| SMS | Spam blocking is an exception subject to review; otherwise remove the permissions | [10208820](https://support.google.com/googleplay/android-developer/answer/10208820) |
| Contacts | `READ_CONTACTS` declaration applies to apps targeting API 37, from 2027-01-27; call screening is a listed use case | [16935362](https://support.google.com/googleplay/android-developer/answer/16935362) |
| 16 KB pages | Updates without support cannot be released from 2027-02-01 | [page-sizes](https://developer.android.com/guide/practices/page-sizes) |
| Upload key | A new upload key, different from the app signing key, is recommended | [9842756](https://support.google.com/googleplay/android-developer/answer/9842756) |
| Closed test | 12 testers for 14 days is required of personal accounts, not stated for organizations | [14151465](https://support.google.com/googleplay/android-developer/answer/14151465) |

## Related project memory

- ADRs: [[../decisions/ADR-017-google-play-distribution|ADR-017]],
  [[../decisions/ADR-005-auth-model|ADR-005]],
  [[../decisions/ADR-010-caller-number-storage|ADR-010]],
  [[../decisions/ADR-011-admin-reveal-is-recorded|ADR-011]],
  [[../decisions/ADR-015-android-release-signing|ADR-015]]

## Decided

| Question | Decision |
| -------- | -------- |
| Invitation button in the `play` build | Kept, so account deletion (in app and web) is required |
| Public server | None run by Neo Matix; accounts exist only on self-hosted instances |
| Web deletion URL | `https://nmcc.neomatix.ltd/account-deletion`, a static page |
| Reviewer access | A dedicated demo instance, never `nmcc.neomatix.ltd` |
| Deletion mode | Per instance: `request` by default, `immediate` if the admin opts in |
| In-app path | The app opens `<server>/compte`; no native deletion screen |
| Admin deleting their account | No self-deletion; the operator erases the instance data |
| Upload key | Separate, in the same sops file; ADR-015 amendment in #147 |

Request mode meets the Play text read on 2026-12-24: users can request deletion in the app
(link) and on the web without reinstalling; we fix one month. Residual review risks: a
reviewer expecting an instant button (say the mode in the App access notes, or set the demo
instance to `immediate`), and the admin account, created on the web `/setup`, which has no
delete button.

## Open questions

The plan assumes the recommendation until the maintainer says otherwise.

| # | Question | Recommendation |
| - | -------- | -------------- |
| 1 | Does the `play` variant allow cleartext HTTP? | No: HTTPS only, so Data safety can say "encrypted in transit". LAN HTTP stays on the GitHub APK |
| 2 | Is data sent to a user-chosen server "collected" for Data safety? | Declare it as collected; Play does not address self-hosting |

The privacy policy and its in-app link are delivered by PR #149; they block submission.

## Success metrics

- The release passes Play review and installs from the store.

## Implementation pointer

[[../plans/PLAN-143-google-play-release|PLAN-143]]
