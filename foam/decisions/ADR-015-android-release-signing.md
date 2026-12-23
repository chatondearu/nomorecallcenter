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
4. Debug builds use the package id `fr.chatondearu.nmcc.debug`.

## Alternatives considered

| Alternative | Why rejected |
| ----------- | ------------ |
| Keystore on one workstation | Lost machine means no more updates |
| GitHub Actions secrets only | Cannot be read back; no local release |
| Separate upload and app signing keys | Two keys to keep; sideload users need the app key anyway |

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
