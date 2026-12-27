# ADR-015 — Android release signing with a sops-encrypted key

- **Status**: accepted
- **Date**: 2026-12-23
- **Tags**: #android #distribution #secrets

## Context

[[ADR-008-distribution-channels|ADR-008]] ships the APK by GitHub Releases. Android accepts an
update only if it is signed with the same key, so the key must survive the loss of a
workstation, and be usable from any workstation now and from CI later.

## Decision

1. **One release key** (RSA 4096, 30 years), later given to Play App Signing as the app
   signing key.
2. Keystore, passwords and alias live in `secrets/android-signing.sops.yaml`, encrypted with
   sops to **age** recipients: the maintainer's workstation key and an offline backup key.
   A CI key is added when CI signs.
3. `pnpm android:release` is the only documented signed build. Gradle reads the key from
   environment variables; without them a release build is unsigned and debug builds and tests
   are unaffected.
4. Debug builds use the package id `fr.chatondearu.nmcc.debug` (replaced, see the
   2026-12-25 package id amendment).

## Amendment (2026-12-24): upload key for Google Play

With Google Play as a channel ([[ADR-017-google-play-distribution|ADR-017]]), a **separate
upload key** (RSA 4096) signs the AAB sent to Play, and nothing else. This revisits the
rejection of "two keys" below: an upload key can be reset, so a leak at upload time does not
expose the app signing key.

- The app signing key is unchanged: it signs the GitHub APK and is given to Play App Signing.
- The upload key lives in the same sops file (`upload_*` entries), added once with
  `pnpm android:signing:upload-key`. `pnpm android:bundle` is the only documented signed AAB
  build; decision 3 still holds for the APK.
- **Lost or leaked upload key**: the Play Console account owner requests an upload key reset
  for the app (App signing page) and sends the certificate of a new key
  ([9842756](https://support.google.com/googleplay/android-developer/answer/9842756)). Users
  are not affected. Procedure: [`doc/android-release.md`](../../doc/android-release.md).

## Amendment (2026-12-25): post-quantum recipients

The recipients of decision 2 are **post-quantum** age keys (`age1pq1…`) only:
`pnpm android:signing:rekey` replaces the X25519 ones and rotates the data key. It covers new
ciphertext only: what is already in public git history still opens with the old keys and holds
the same signing key. `pnpm android:signing:play-export` is the only documented way to hand the
app signing key to Play App Signing (PEPK).

## Amendment (2026-12-25): package id `net.neomatix.nmcc`

The installed package id is `net.neomatix.nmcc` (debug: `net.neomatix.nmcc.debug`, replacing
decision 4). It was the intended id, and the Play Console app already uses it. The Kotlin
`namespace` and source packages stay `fr.chatondearu.nmcc`. The signing keys do not change.

**GitHub 0.4.0 users must uninstall the old app once and lose its local data** (rules,
journal, settings): Android treats the new id as another app. Until they uninstall it, both
apps are installed side by side.

## Amendment (2026-12-27): CI signs the Play AAB

`.github/workflows/play-bundle.yml` builds the AAB of a `v*` tag and signs it with the
**upload key** only, held as secrets of the environment `play-release` (maintainer approval,
`v*` tags only). Gradle builds unsigned in a job without secrets; the approved job signs with
`jarsigner` and runs no build code. CI gets **no age key** (this replaces "a CI key is added
when CI signs" in decision 2) and never the app signing key: the GitHub APK stays built
locally. `pnpm android:bundle` still works. Limits of the approval:
[`doc/android-release.md`](../../doc/android-release.md#from-ci).

## Alternatives considered

| Alternative | Why rejected |
| ----------- | ------------ |
| Keystore on one workstation | Lost machine means no more updates |
| GitHub Actions secrets only | Cannot be read back; no local release |
| Separate upload and app signing keys | Two keys to keep; sideload users need the app key anyway (revisited for Play uploads, amendment above) |

## Consequences

- **The ciphertext is public for good** if the repository is public: clones, forks and history
  keep it. Removing a recipient or rewriting the file does not revoke old copies. Whoever
  obtains any recipient's private age key, at any later date, gets the signing key.
- A leaked signing key cannot simply be replaced for sideload users: they reinstall.
- Losing every age private key loses the signing key.
- A debug install is a separate app. Builds installed before this decision keep the id
  `fr.chatondearu.nmcc`, are debug-signed, and must be uninstalled before the release APK.
- An F-Droid main-repository build is signed by F-Droid, unless the build is made
  reproducible; its users cannot switch to the GitHub APK without reinstalling.

## References

- [`doc/android-release.md`](../../doc/android-release.md)
- [[ADR-008-distribution-channels|ADR-008]]
