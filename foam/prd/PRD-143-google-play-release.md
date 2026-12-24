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
- [ ] A user can delete their account and its data

## Non-goals

- Privacy policy page (handled separately)
- F-Droid submission, iOS, a hosted public instance
- Play-only features (billing, ads, analytics, Play services)

## Requirements

### Functional

- [ ] Account deletion in the app and on the web (#145)
- [ ] `play` AAB without SMS permissions or SMS UI (#147)
- [ ] Play Console checklist: Data safety, listing FR+EN, screenshots, app access, content
      rating, Play App Signing (#148)

### Non-functional

- [ ] Target API 36, 16 KB page compatible (#146)

## Play policy facts (read 2026-12-24)

| Topic | Fact | Source |
| ----- | ---- | ------ |
| Account deletion | In-app path and web link when an account can be created in the app, or through a web flow the app sends to | [13327111](https://support.google.com/googleplay/android-developer/answer/13327111) |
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

## Open questions

The plan assumes the recommendation until the maintainer says otherwise.

| # | Question | Recommendation |
| - | -------- | -------------- |
| 1 | Which URL does Play get for web account deletion, when every instance is self-hosted? | A static page on a Neo Matix or project domain: delete in the app, on `<instance>/compte`, or ask the instance admin |
| 2 | Which instance and account do reviewers get? | A dedicated demo instance with a member account, not the production one |
| 3 | May the only admin delete their account? | No; the instance would reopen first-admin setup |
| 4 | Does the `play` variant allow cleartext HTTP? | No: HTTPS only, so Data safety can say "encrypted in transit". LAN HTTP stays on the GitHub APK |
| 5 | Separate upload key for Play? | Yes, stored in the same sops file; amends ADR-015 for uploads only |
| 6 | Is data sent to a user-chosen server "collected" for Data safety? | Declare it as collected; Play does not address self-hosting |

Also outside this plan: Play requires the privacy policy link **inside the app**, not only on
the listing. It belongs to the privacy policy work and blocks submission.

## Success metrics

- The release passes Play review and installs from the store.

## Implementation pointer

[[../plans/PLAN-143-google-play-release|PLAN-143]]
