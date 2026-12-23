# PLAN-69 — Design tokens for web and Android

- **Status**: verify
- **PRD**: [[../../prd/PRD-69-design-tokens-and-web-kit|PRD-69]]
- **GitHub**: [#69](https://github.com/chatondearu/nomorecallcenter/issues/69)
- **Date**: 2026-12-22

## Summary

Fix the unreadable primary button first (ADM-01). Then promote the prototype token generator so one script writes the colour roles (light, dark, status, accent, brand) for the web preset and for Android, and wire dark theme on both.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../../decisions/ADR-009-design-system\|ADR-009]] | Seed `#1A6352`, `SchemeTonalSpot`, generated output canonical (amendment 2026-12-21); decision 4: Android tokens exported from the shared source; no raw hex in components |
| [[../../decisions/ADR-003-android-client-stack\|ADR-003]] | Compose Material 3 |
| [[../../decisions/ADR-004-backend-stack\|ADR-004]] | pnpm workspace, `@nmcc/shared` owns the Uno preset |

Do not violate accepted ADRs without superseding them.

## Scope

### In scope

- `modules/shared/app/components/FilledButton.vue`, `visual-kit.test.ts`
- `design/tokens/` (generator, JSON), `design/prototypes/generate-tokens.mjs` (becomes a thin caller or is replaced)
- `modules/shared/unocss/` (`m3.ts`, `preset.ts`, `m3.test.ts`)
- `android/app/src/main/java/fr/chatondearu/nmcc/ui/theme/` (`Color.kt`, `Theme.kt`), `android/app/src/main/res/values/themes.xml` (+ `values-night`)
- ADR-009 (note: decision 4 built), `DESIGN.md` § Seed & colors

### Out of scope

- New web components, Reka UI, fonts, type scale (#70)
- Using status or accent roles in screens (#75 and later, #79 and later)
- Removing the static palette aliases (`bg-primary`, `text-error`): pages still use them until their own issues

## Technical approach

1. **ADM-01** — `FilledButton.vue:15`: `bg-system-primary text-system-on-primary`. Replace the class-name assertions of `visual-kit.test.ts` with a role-pair test: for each component, a declared list of (text role, background role) pairs, contrast computed from the generated light and dark values, threshold 4.5 (3 for borders).
2. **Generator** — move the logic of `design/prototypes/generate-tokens.mjs` to `design/tokens/generate.mjs`. Inputs stay in a small hand-edited source (seed, status source colours, accent, radii, spacing); outputs are generated files. Keep the `registerHooks` resolve shim (material-color-utilities 0.4.0 has extensionless imports; Node ≥ 22.15). Outputs:
   - `design/tokens/md3-colors.json` with `light`, `dark` (all roles incl. status and accent), `brand`, `radius`, `spacing`. Drop the Stitch `light` snapshot and the `semantic` block (its three hexes become the status sources in the input file).
   - `android/.../ui/theme/Color.kt`, `val`s per role for light and dark, header "GENERATED".
   - `design/prototypes/assets/tokens.css`, unchanged in content.
   - `--check` mode: regenerate in memory, diff with the files, exit 1 when stale.
3. **Web preset** — `m3.ts` builds `md3Theme.light` / `.dark` from the JSON (the tonal palettes for the static aliases can keep using the library). `preset.ts`: emit status, accent and brand variables with the roles; replace `.dark { … }` with `@media (prefers-color-scheme: dark) { :root { … } }`; `theme.colors.status` maps to the variables instead of fixed hexes.
4. **Android** — `Theme.kt`: `lightColorScheme(...)` and `darkColorScheme(...)` from `Color.kt`, `isSystemInDarkTheme()`; a `NmccExtendedColors` data class (status ×12, accent ×4, brand ×3) provided by a `staticCompositionLocalOf`. `themes.xml`: parent `android:Theme.Material.NoActionBar` in `values/` light and `values-night/` dark variant (or `DayNight` if a compat theme is already on the classpath; check before adding a dependency).
5. **Wiring** — root script `tokens:generate` and `tokens:check`; `@nmcc/shared` `test` runs the check before vitest.

## Tasks

- [x] ADM-01 fix and role-pair kit test (first commit)
- [x] Generator promoted to `design/tokens/generate.mjs`, with `--check`
- [x] JSON regenerated, Stitch snapshot removed; consumers of `tokens.light` / `tokens.semantic` updated
- [x] Web preset reads the JSON; dark under `prefers-color-scheme`; status / accent / brand variables
- [x] `Color.kt` generated; `Theme.kt` light + dark + extended colours; `themes.xml` day / night
- [x] `tokens:generate`, `tokens:check` scripts; check wired into the shared test
- [x] ADR-009 note, `DESIGN.md` § Seed & colors, `foam/index.md` plan status

## Implementation notes (2026-12-22)

- Hand-edited input: `design/tokens/source.json`. `design/prototypes/generate-tokens.mjs` is replaced, not kept as a caller; its stdout contrast report compared against the retired snapshot and is gone (the role-pair test covers the kit pairs).
- `Color.kt` holds a `NmccRoles` class with `NmccLightRoles` and `NmccDarkRoles`, so `Theme.kt` maps the roles to the `ColorScheme` once (`lightColorScheme().copy(…)`, `darkColorScheme().copy(…)`).
- The default static aliases (`bg-primary`, `text-primary`, `text-error`, `border-error`) resolve to the role variable. Tone 40 equals the role in light (tested), and a fixed tone 40 is about 2.9:1 as text on the dark surface. Numbered tones (`primary-40`) stay static.
- Android uses of `primaryContainer` as a dark block moved to `primary`: protection card, selected TTL chip, stats bars.
- Border pairs: only `EffectChips` is asserted at 3:1. The `outline-variant` borders of `OutlinedField` and `TtlChips` (ADM-05) are left to #70, which replaces both components.
- `modules/shared/tsconfig.json` gained `.nuxt/nuxt.node.d.ts` (own commit): `pnpm typecheck` failed on `defineNuxtConfig` before this work.

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| Android colours shift 13 tones lighter (10.27:1 → 6.44:1 on filled buttons) and a screen written for the dark snapshot becomes unreadable | `primaryContainer` is now light: grep its uses in `ui/` and switch dark-block uses to `primary` (protection card, `TtlChipRow`); build and look at the five routes |
| A page relies on `tokens.semantic.*` | grep before removing; map to the status variables |
| The generator hook breaks on a Node bump | it is covered by `tokens:check` in the test run |

## Test plan

- [x] `m3.test.ts`: light `primary` is `#0f6b57`; every role of the JSON has a CSS variable; dark differs from light
- [x] Role-pair test fails if `FilledButton` is put back on `primary-container`
- [x] `tokens:check` fails after a hand edit of `Color.kt`
- [ ] Android: debug build done; the five routes of `design/android-routes.json` in light and dark were not captured (no emulator in the worker session)

## Verification

- [x] `pnpm install`, `pnpm test`, `pnpm typecheck`, `pnpm build`
- [x] `cd android && ./gradlew :matcher:test :app:assembleDebug` (run as `nix develop -c ./android/gradlew -p android …`)
- [x] Update foam / ADR-009 as listed
