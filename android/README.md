# Android client

Kotlin + Jetpack Compose Call Screening app (ADR-003, minSdk 29). Distribution:
**GitHub Releases** (APK) + **F-Droid**-oriented builds + **Google Play** (ADR-017).

| Variant | Differences |
| ------- | ----------- |
| `github` (default) | SMS filter, `http://` instances allowed; also for F-Droid |
| `play` | No SMS permission, receiver or wording; HTTPS only |

Code that needs SMS permissions lives in `app/src/github/`.

## Modules

| Module | Role |
| ------ | ---- |
| `:matcher` | Pure JVM rule matcher (prefix/exact/TTL) + unit tests |
| `:app` | Compose UI, Better Auth login, sync, `CallScreeningService`, stats |

## Prerequisites

- JDK 17+
- Android SDK (`ANDROID_HOME`) with platform 36 for assemble
- Optional: self-hosted API for sync/stats (`doc/api.md`) — **not required** for call/SMS filtering (offline bundled FR list + local rules)

## Block lists on the phone

The bundled list (`assets/default_list.json`) and the instance's list are stored
apart, each with its own revision (ADR-016). Screening, the SMS filter, the number
test and the rules screen read both.

- A newer asset replaces only the bundled list; what was switched off stays off.
- The asset is generated: edit `modules/db/data/arcep-lists.json`, raise `bundleRevision`,
  run `pnpm lists:bundle` (a test fails while the committed asset differs).
- Sync asks for the whole server list (`since=0`) when the phone holds none.
- Changing the instance address drops the server list until the next sync.
- Nothing is sent to an instance before the user accepts the disclosure for that server
  URL; refusing keeps the app local. Calls are queued only while signed in with that
  consent, and never sent to another server. Signing out forgets the consent. The
  contacts prompt has its own disclosure.

## Call screening order

First match wins (PRD-172): hidden number (setting), personal allow, personal block,
device contact (rings), "Contacts only" (blocks the rest), block lists. Contacts are looked
up on the phone whenever `READ_CONTACTS` is granted.

The `github` SMS filter uses the same order, without the hidden-number and "Contacts only"
steps: a contact's SMS is delivered even from a listed range. Alphanumeric sender IDs are
never looked up in contacts.

## Verify (no Android SDK required)

```bash
cd android
export JAVA_HOME="$(/usr/libexec/java_home 2>/dev/null || echo /opt/homebrew/opt/openjdk@17)"
export PATH="$JAVA_HOME/bin:$PATH"
./gradlew :matcher:test
```

## Debug APK

```bash
cd android
export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@17}"
export ANDROID_HOME="${ANDROID_HOME:-/opt/homebrew/share/android-commandlinetools}"
./gradlew :app:assembleDebug
# APKs: app/build/outputs/apk/{github,play}/debug/app-{github,play}-debug.apk
# Copy also landed at ../dist/nmcc-debug.apk when built for local validation
```

Offline validation: open the app → enable Call Screening role → optionally allow SMS → add a personal rule or rely on the bundled ARCEP prefixes (NPV and premium-rate `0892`). No login required.

## Release builds

Signed APK (`pnpm android:release`) and Play AAB (`pnpm android:bundle`), see
[`doc/android-release.md`](../doc/android-release.md).
Debug builds install as `net.neomatix.nmcc.debug`, next to the release app.

Unsigned artifacts, without the signing key:

```bash
cd android
./gradlew :app:assembleGithubRelease :app:bundlePlayRelease
# APK: app/build/outputs/apk/github/release/app-github-release-unsigned.apk
# AAB: app/build/outputs/bundle/playRelease/app-play-release.aab
```

Suggested Release checklist:

1. Tag `vX.Y.Z`; attach the signed APK (the AAB only goes to Play).
2. Notes: instance URL is user-configured; grant **Call Screening** after install.
3. Point operators at root README self-host smoke + this file.

Signing: the release key is sops-encrypted in the repository (ADR-015). Forks use
their own key; unsigned release artifacts build without any.

## F-Droid-oriented notes

MVP dependencies are AndroidX / OkHttp / Kotlin only — **no** Play Services,
Firebase, or proprietary Google Maven-only SDKs in `app/build.gradle.kts`.

For an F-Droid recipe (own repo or upstream submission):

- Build: `cd android && ./gradlew :app:assembleGithubRelease`
- `applicationId`: `net.neomatix.nmcc`
- Min SDK 29; target/compile SDK 36
- AntiFeatures to expect: needs a reachable self-hosted API (Network)
- Do not add Play Billing, SafetyNet/Play Integrity, or GMS-only push for MVP

Official F-Droid inclusion vs a self-hosted fdroidrepo is an ops choice (PRD open
question) — not a product gate.

## Manual path (device)

Local stack, LAN `BETTER_AUTH_URL`, and `installGithubDebug`: [`doc/local-development.md`](../doc/local-development.md). Emulator screenshots: [`design/android-emulator.md`](../design/android-emulator.md).

1. Point the app at your instance base URL (emulator → `http://10.0.2.2:3000`).
2. Sign in with email/password (Better Auth session cookie).
3. Grant **Call Screening** role — Home does **not** claim “protected” until the role is held (ADR-008).
4. Sync lists + personal rules; create a personal TTL rule; optionally propose to global.
5. Stats: personal counters; optional instance aggregates.

Silent reject is the default when a shared-list prefix or active personal rule matches.

Device acceptance (physical API 29+ silent reject of a seeded prefix) remains a
manual check before calling MVP “shipped” in the PRD.
