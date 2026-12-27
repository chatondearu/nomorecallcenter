# Android release signing

Two variants, one package id and app signing key
([ADR-017](../foam/decisions/ADR-017-google-play-distribution.md)):

| Variant | Output | Channel | SMS filter | `http://` instance |
| ------- | ------ | ------- | ---------- | ------------------ |
| `github` (default) | APK | GitHub Releases, F-Droid | yes | allowed |
| `play` | AAB | Google Play | no | refused (HTTPS only) |

A phone can move between the two without reinstalling, if the version code does not go down.
**A Play install over a GitHub install drops the SMS filter**, and an instance reached over
`http://` stops syncing.

The package id is `net.neomatix.nmcc`. GitHub 0.4.0 and earlier used `fr.chatondearu.nmcc`:
those users uninstall the old app once and **lose its local data** (rules, journal, settings).
In the new app they grant the call screening role and the permissions (SMS included) again, and
sign in again. Say so in the release notes.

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

1. On the new machine, create its key (step 1 above, with `age-keygen -pq` once the secrets
   are rekeyed) and copy the public key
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
- Play App Signing receives this same key as the app signing key.

## First Play release (once, in this order)

Run on the up-to-date default branch, on a machine that can decrypt the secrets. Commits go
through a branch and a PR as usual.

1. **Rekey to post-quantum age keys.** Append a new identity to the workstation key file (keep
   the old one, it is needed to decrypt), and write a new backup key to an offline medium:

   ```bash
   mise exec -- age-keygen -pq >> ~/.config/sops/age/keys.txt
   mise exec -- age-keygen -pq -o /path/to/usb/nmcc-backup-age-pq.txt
   nix develop -c pnpm android:signing:rekey age1pq1<backup public key>
   ```

   The recipients become exactly the `age1pq1` identities of the local key file and that backup
   key. Other workstations must be added again (below). If it fails, `.sops.yaml` and the
   secrets are left as they were; after a kill or a power cut, `git restore .sops.yaml secrets`.
   Check the new backup key alone decrypts (step 4 of the first setup, with the new file).

   **Rekeying does not protect the ciphertext already in public git history**: the old keys
   still open it, and it holds the same signing key. Keep or destroy them accordingly.

2. Commit:

   ```bash
   git add .sops.yaml secrets
   git commit -m "chore(android): rekey the signing secrets to post-quantum age keys"
   ```

3. **Create the upload key** and commit:

   ```bash
   nix develop -c pnpm android:signing:upload-key
   git add secrets/android-signing.sops.yaml
   git commit -m "chore(android): add the encrypted Play upload key"
   ```

4. **Export the app signing key.** In the Play Console (App signing, "export and upload a key
   from a Java keystore"), download `encryption_public_key.pem` and `pepk.jar`, outside the
   repository. Then:

   ```bash
   nix develop -c pnpm android:signing:play-export ~/Downloads/nmcc-play/encryption_public_key.pem ~/Downloads/nmcc-play/pepk.jar ~/Downloads/nmcc-play/app-signing-key.zip
   ```

   It runs PEPK with `--rsa-aes-encryption --include-cert` on the app signing key (alias
   `nmcc`, not the upload key). The passwords go to PEPK on stdin through a small Java
   launcher, because PEPK itself only prompts on a terminal. If the command Play Console shows
   uses other flags, stop and compare.

5. Upload the zip in the Play Console **before the first release**, then delete it:

   ```bash
   rm ~/Downloads/nmcc-play/app-signing-key.zip
   ```

6. Build the bundle (`pnpm android:bundle`, [below](#google-play-bundle)) and upload it to
   internal testing.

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
   cp android/app/build/outputs/apk/github/release/app-github-release.apk nmcc-X.Y.Z.apk
   gh release create vX.Y.Z nmcc-X.Y.Z.apk --verify-tag --generate-notes
   ```

## Google Play bundle

The AAB is signed with a separate **upload key** (ADR-015 amendment), kept in the same sops
file, created once ([first Play release](#first-play-release-once-in-this-order)). The current
upload key is **active on Play from 2026-12-29 05:22**: Play refuses bundles signed with it
before.

### From CI

Pushing a `v*` tag starts `.github/workflows/play-bundle.yml`:

1. `build` checks that the tag is `v<versionName>` and builds the AAB **unsigned**, without any
   secret.
2. `sign` waits for the **maintainer's approval**: open the run in the Actions tab, "Review
   deployments", tick `play-release`, approve. It signs with `jarsigner` and fails unless the
   certificate SHA-256 is
   `3f7b07c4561ac0736486f444864aa60a6ad5bbcddc31962fdd54f4686dae0505`.
3. `release` attaches the AAB to the GitHub release of the tag, draft included, if there is one.

Download `nmcc-X.Y.Z-play.aab` from the release, or the `play-aab` artifact of the run (a zip),
and upload it in the Play Console. If the release is created after the run, attach the file by
hand. The APK is never built or signed by CI ([Release](#release)).

The upload key is in the `play-release` environment as `ANDROID_UPLOAD_KEYSTORE_BASE64`,
`ANDROID_UPLOAD_STORE_PASSWORD`, `ANDROID_UPLOAD_KEY_ALIAS` and `ANDROID_UPLOAD_KEY_PASSWORD`.
No age key and no app signing key are in CI. After an upload key reset, update these four
secrets and the SHA-256 in the workflow.

**Limits of the approval**:

- It approves **everything at the tagged commit**, the workflow file and the signing script
  included, and that commit does not have to be on the default branch. Before approving, check
  that the run's commit is the reviewed release commit.
- It does not inspect the bundle: a compromised build dependency would be signed like any other.
- Whoever can change the environment or the tag ruleset (repository admins) can bypass it.
- Play publication stays a separate, manual step.

### Locally

From the release commit:

```bash
nix develop -c pnpm android:bundle
```

It prints the path (`android/app/build/outputs/bundle/playRelease/app-play-release.aab`) and
the upload certificate SHA-256, and fails if it cannot sign. Upload that file in the Play
Console.

### Lost or leaked upload key

The Play Console account owner requests an upload key reset for the app (App signing page) and
provides the certificate of a new key; see
[Play Console help](https://support.google.com/googleplay/android-developer/answer/9842756).

1. Remove the four `upload_*` entries with `nix develop -c sops secrets/android-signing.sops.yaml`.
2. `nix develop -c pnpm android:signing:upload-key`, `nix develop -c pnpm android:bundle`,
   commit the secrets file. For CI, update the four secrets of the `play-release` environment
   and the expected SHA-256 in `.github/workflows/play-bundle.yml`.
3. Export the new certificate from the signed bundle and send it with the request:

   ```bash
   nix develop -c keytool -printcert -rfc -jarfile android/app/build/outputs/bundle/playRelease/app-play-release.aab > upload-certificate.pem
   ```

The app signing key does not change, so installed apps are not affected.
