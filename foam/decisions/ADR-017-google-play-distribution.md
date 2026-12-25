# ADR-017 — Google Play as a distribution channel

- **Status**: accepted
- **Date**: 2026-12-24
- **Tags**: #distribution #android #privacy

## Context

[[ADR-008-distribution-channels|ADR-008]] left Google Play out of the MVP. The maintainer now
publishes the first Android version on Play, with the organization account of Neo Matix Limited.

Play adds constraints ([[../prd/PRD-143-google-play-release|PRD-143]] lists the sources):
SMS permissions need a reviewed exception, accounts need a deletion path, and new apps must
target API 36.

## Decision

1. **Google Play is a distribution channel**, published by Neo Matix Limited. This amends
   ADR-008 decision 1; the rest of ADR-008 stands.
2. **The GitHub Releases APK stays**, with the SMS filter. F-Droid stays as ADR-008 says.
3. **Two build variants**: `github` (also for F-Droid) and `play`. The `play` variant has no
   `RECEIVE_SMS`, no `READ_SMS` and no SMS UI.
4. **Same package id (`fr.chatondearu.nmcc`, replaced by `net.neomatix.nmcc`: see the
   2026-12-25 amendment) and same app signing key** for both: the key of
   [[ADR-015-android-release-signing|ADR-015]] is given to Play App Signing. A phone can move
   between the two without reinstalling, if the version code does not go down.
5. **Every instance has a `/compte` page** where a user downloads their data (JSON) and asks
   for deletion with their password; the app opens it. A per-instance setting picks the mode:
   `request` (default: an admin processes it within one month) or `immediate` (the admin opts
   in). Company or managed instances must not lose accounts on a single tap; Play asks that
   users can request deletion, not that it is instant. Deactivation is not deletion. The sole
   admin has no self-deletion: the operator erases the instance data.
6. **Nothing is sent to an instance without in-app disclosure and consent**, in both variants;
   no event is queued before it. Consent holds for one server URL.

## Amendment (2026-12-25): package id `net.neomatix.nmcc`

The id of decision 4 is now `net.neomatix.nmcc`, still shared by both variants
([[ADR-015-android-release-signing|ADR-015]] amendment). **GitHub 0.4.0 users must uninstall
once and lose their local data**; the move between channels without reinstalling applies to
installs of the new id.

## Alternatives considered

| Alternative | Why rejected |
| ----------- | ------------ |
| Keep the SMS filter on Play and file the permissions declaration | Spam blocking is a listed exception, but each grant is subject to Google review; a refusal blocks the first release |
| Play only, stop the GitHub APK | Loses the SMS filter and the users who avoid Play |
| A separate package id for Play | No move between channels; two identities to maintain |

## Consequences

- **Positive**: Wider reach, updates without unknown sources.
- **Negative**: Two variants to build and test; the Play users have no SMS filter; Play policy
  changes become maintenance (Contacts policy when targeting API 37).
- **Constraint**: Code that needs SMS permissions lives in the `github` source set only.

## References

- Issues [#143](https://github.com/chatondearu/nomorecallcenter/issues/143),
  [#144](https://github.com/chatondearu/nomorecallcenter/issues/144)
- [[ADR-005-auth-model|ADR-005]], [[ADR-010-caller-number-storage|ADR-010]],
  [[ADR-011-admin-reveal-is-recorded|ADR-011]]
