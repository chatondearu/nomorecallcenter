# PLAN-84 — UI parity check between Android and web

- **Status**: in review (`pnpm ui:parity` as a chain and the capture script are first run by CI)
- **PRD**: [[../../prd/PRD-84-ui-parity-check|PRD-84]]
- **GitHub**: [#84](https://github.com/chatondearu/nomorecallcenter/issues/84)
- **Date**: 2026-12-22

## Summary

Three layers behind `pnpm ui:parity` and one CI workflow: token equality across the JSON, the web preset and the Android theme; colour roles of button, chip, card and banner on both platforms against one contract; captures of registered screens next to their prototype. Layers 1 and 2 gate; layer 3 reports.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../../decisions/ADR-009-design-system\|ADR-009]] | One generated token source (decision 4, amendment 2026-12-21); two expressions: geometry is not compared across platforms; no raw hex in components |
| [[../../decisions/ADR-003-android-client-stack\|ADR-003]] | Compose Material 3; the matcher module is untouched |
| [[../../decisions/ADR-004-backend-stack\|ADR-004]] | pnpm workspace; tests of the shared layer run with vitest in `@nmcc/shared` |

Do not violate accepted ADRs without superseding them.

## Scope

### In scope

- `design/tokens/component-roles.json`, `design/parity.json`
- `scripts/ui-parity-*.mjs` (tokens, components, captures), root `package.json` scripts
- `modules/shared/unocss/*.test.ts` (preset output against the JSON), `modules/shared/app/components/visual-kit.test.ts` (reads the contract)
- A specimen page for the web kit, reachable in development and test only
- `android/app/build.gradle.kts` (test dependencies), `android/app/src/test/**` (theme test, specimen screenshot test), a specimen composable in the debug or test source set
- `.github/workflows/ui-parity.yml`
- `AGENTS.md` (verify line), `doc/local-development.md`, a new ADR, `.gitignore` if the sheet folder is not covered

### Out of scope

- Redesign of any screen; new kit components (Banner and Chip come from #70)
- Emulator in CI; pixel thresholds; site pages
- Branch protection (maintainer setting; report it in the PR)

## Technical approach

1. **Layer 1, web.** A vitest in `@nmcc/shared` builds the CSS of the preset with UnoCSS's generator, extracts the role custom properties of the light block and of the `prefers-color-scheme: dark` block (#69 emits both), and compares every role of `design/tokens/md3-colors.json` (`light`, `dark`, status, accent, `brand`). It extends `m3.test.ts`; it does not replace `tokens:check` (stale files), it checks what the preset emits.
2. **Layer 1, Android.** A JVM unit test in `android/app/src/test` reads the same JSON from the repository root and compares it with the `ColorScheme` values and the extended colours that `Theme.kt` builds (#69: `lightColorScheme`, `darkColorScheme`, `NmccExtendedColors`). It tests the wiring (`primary` is fed by the `primary` token), which a text diff of `Color.kt` does not. Add `testImplementation` JUnit and a JSON parser already on the classpath if there is one (`org.json` is Android-only: check before adding a dependency).
3. **Allowlist.** Roles the Android `ColorScheme` has no slot for, or the web never emits, go in a short list inside the test with one reason each. An unlisted difference fails.
4. **Contract.** `design/tokens/component-roles.json`, entries `button.filled`, `button.tonal`, `chip.selected`, `chip.unselected`, `card`, `banner.watch`, `banner.error`, each `{ container, content, outline? }` as role names. Values come from the hub specimens and `kit.css` for web, and must be what stock Material 3 uses on Android; where the two differ, the prototype pages decide and the Android composable sets the colour explicitly. `visual-kit.test.ts` (role pairs of #69 and #70) reads this file instead of an inline list.
5. **Layer 2, web.** A specimen page renders each entry with `data-parity="<entry>"`. Put it where it needs no session and is not shipped as a product route: a page of the shared layer registered only when `import.meta.dev` or a test flag is set. `scripts/ui-parity-components.mjs` starts that app, opens the page with `scripts/playwright-browser.mjs` in light and dark, reads `getComputedStyle` (background, colour, border colour), and compares with the token values of the contract.
6. **Layer 2, Android.** A specimen composable draws the same entries with stock components and the app theme. A JVM screenshot test (Robolectric with a Compose screenshot library such as Roborazzi; both test-only, Apache-2.0) renders it in light and dark and writes one PNG per entry. Read the container colour from a solid area and the content colour from the component's colours object or the dominant non-container colour of the label area; state the method in the PR. If the JVM renderer cannot run with `compileSdk` 35, fall back to reading the colours through a Compose test rule without pixels, and say so.
7. **Layer 3.** `design/parity.json`: `[{ surface: "admin", route: "/login", prototype: "admin/01-login.html", state: "idle" }]`. `scripts/ui-parity-captures.mjs` reuses the capture logic of `scripts/design-capture.mjs` and `design/prototypes/admin/capture.mjs` (state switch, 1440 and 375, light and dark, problem list), captures both sides and composes a sheet per pair under `design/shots/parity/`. Android pairs use the JVM screenshots of the registered screens when the slice provides them; otherwise the sheet shows the prototype with a "no product capture" label and the job reports it without failing. Exit 1 on: capture impossible, script error, horizontal overflow, control under 44 px below `md`.
8. **Scripts.** `ui:parity:tokens` (vitest filter + `./gradlew :app:testDebugUnitTest --tests '*ThemeParity*'`), `ui:parity:components`, `ui:parity:captures`, `ui:parity` (all three). The token vitest is part of `pnpm test`.
9. **CI.** `.github/workflows/ui-parity.yml`, triggers `pull_request` and `push` to `main`. Job `gate`: checkout, pnpm with the version of `packageManager`, Node from `mise.toml`, JDK 17, Android SDK 35, Playwright browser, then layers 1 and 2. Job `captures`: compose stack as `pnpm smoke` starts it, `pnpm design:auth`, layer 3, `actions/upload-artifact` of the sheets. Pin actions by major version as `oci.yml` does.
10. **Memory.** A new ADR: the gate, what each layer compares, why pixels do not gate. `AGENTS.md` verify line gains `pnpm ui:parity`.

## Tasks

- [x] Preset-output test against the JSON, light and dark
- [x] Android theme test against the JSON; allowlist with reasons
- [x] `component-roles.json`; kit role-pair test reads it
- [x] Web specimen page and Playwright reader
- [x] Android specimen composable and JVM screenshot test
- [x] `parity.json`, capture script, side-by-side sheet, `/login` registered (script not run yet)
- [x] Root scripts `ui:parity*` (not run through pnpm yet)
- [x] `ui-parity.yml` with gate and capture jobs
- [x] ADR, `AGENTS.md`, `doc/local-development.md`
- [x] PR note: required status check to enable

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| The JVM screenshot stack does not support the project's SDK or Compose versions | Fallback in step 6; the token layer and the web component layer still gate |
| The specimen page ships in the production build | Registered only in development or under a test flag; a test asserts the production build has no such route |
| CI time and flakiness of the capture job | It is a separate job and gates only on capture errors; retries are not added until a flake is observed |
| Android SDK setup in CI differs from the flake used locally | Pin the same SDK and build-tools versions as `flake.nix`; state them in the workflow |
| Slices forget to register their screens | Each slice plan lists it as a task; the capture job prints the product routes of `design/routes.json` and `design/android-routes.json` that have no pair |

## Test plan

- [ ] Mutation checks, each must turn the right layer red and name the role: change one light hex in the preset output; change one dark value in `Theme.kt`; put `FilledButton` back on `primary-container`; give the Android chip another container colour
- [ ] `pnpm ui:parity` green on the branch
- [ ] The workflow runs on the PR; the artefact holds the `/login` sheet
- [ ] `pnpm build` output has no specimen route

## Verification

- [ ] `pnpm install`, `pnpm test`, `pnpm typecheck`, `pnpm build`, `pnpm ui:parity`
- [ ] `cd android && ./gradlew :matcher:test :app:testDebugUnitTest :app:assembleDebug`
- [ ] Update foam: ADR, `foam/index.md` plan status
