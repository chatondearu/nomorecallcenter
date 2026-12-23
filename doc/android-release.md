# Android release signing

Decision and risks: [ADR-015](../foam/decisions/ADR-015-android-release-signing.md). The
encrypted key is `secrets/android-signing.sops.yaml`. `nix develop` provides JDK, Android SDK,
`sops` and `age`; `mise install` provides `sops` and `age` alone.

Both age key types work: X25519 (`age1...`, what the pinned age 1.3.2 generates) and
post-quantum (`age1pq1...`, about 2000 characters; `age-keygen -pq`, and the default from age
1.4). Keep `sops` and `age` at the versions of `mise.toml` or newer.

## First setup (once, by the maintainer)

1. Workstation age key, if `~/.config/sops/age/keys.txt` does not exist:

   ```bash
   mkdir -p ~/.config/sops/age
   nix develop -c age-keygen -o ~/.config/sops/age/keys.txt
   ```

2. Backup key, written to an offline medium (not to the workstation disk). Note the public key
   it prints (`age1...`):

   ```bash
   nix develop -c age-keygen -o /path/to/usb/nmcc-backup-age.txt
   ```

3. Create the signing key and commit it:

   ```bash
   nix develop -c pnpm android:signing:setup age1<backup public key>
   git add .sops.yaml secrets/android-signing.sops.yaml
   git commit -m "chore(android): add the encrypted release signing key"
   ```

The script writes `.sops.yaml`, generates the keystore and encrypts it at once. It refuses to
run if either file exists.

4. Check the backup before relying on it, with the medium plugged in. `sops` also reads the
   default `keys.txt`, so `XDG_CONFIG_HOME` hides the workstation key: success proves the
   backup key alone decrypts.

   ```bash
   nix develop -c env XDG_CONFIG_HOME=/nonexistent SOPS_AGE_KEY_FILE=/path/to/usb/nmcc-backup-age.txt sops decrypt secrets/android-signing.sops.yaml > /dev/null
   ```

## Adding a workstation

1. On the new machine, create its key (step 1 above) and copy the public key
   (`age-keygen -y ~/.config/sops/age/keys.txt`).
2. On a machine that can already decrypt, append that public key to the comma-separated `age:`
   line of `.sops.yaml`, then:

   ```bash
   nix develop -c sops updatekeys secrets/android-signing.sops.yaml
   ```

3. Commit both files and pull them on the new machine.

On macOS, plain `sops` commands need `SOPS_AGE_KEY_FILE=~/.config/sops/age/keys.txt`; the
`pnpm` scripts set it.

Removing a recipient (`updatekeys` again) does not revoke copies already in git history.

## Backup

- Keep the backup age private key offline, in two places if possible.
- Losing all age keys loses the signing key, and with it the ability to update installed apps.
- Play App Signing, later, receives this same key as the app signing key.

## Release

1. Raise `versionCode` and `versionName` in `android/app/build.gradle.kts`; merge the PR.
2. On the up-to-date default branch:

   ```bash
   git tag vX.Y.Z
   git push origin vX.Y.Z
   ```

   A `v*` tag also publishes the OCI images (`.github/workflows/oci.yml`).
3. Build the signed APK from that commit:

   ```bash
   nix develop -c pnpm android:release
   ```

   It prints the APK path and the certificate SHA-256, and fails if it cannot sign. The
   SHA-256 must be the same at every release.
4. Attach the APK to the GitHub release:

   ```bash
   cp android/app/build/outputs/apk/release/app-release.apk nmcc-X.Y.Z.apk
   gh release create vX.Y.Z nmcc-X.Y.Z.apk --verify-tag --generate-notes
   ```
