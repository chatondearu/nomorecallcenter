# PLAN-71 — Brand identity

- **Status**: verify
- **PRD**: [[../../prd/PRD-71-brand-identity|PRD-71]]
- **GitHub**: [#71](https://github.com/chatondearu/nomorecallcenter/issues/71)
- **Date**: 2026-12-22

## Summary

Export the validated identity into the product: adaptive launcher icon and notification icon in `android/` resources, a silent notification channel, and the logo, the 23-icon stroke set and the four illustrations as reusable pieces on Android and in `@nmcc/shared`. Record the identity and the icon-set decision in ADR-012.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../../decisions/ADR-009-design-system\|ADR-009]] | Role colours only; the three fixed brand colours come from the generated tokens (#69) |
| [[../../decisions/ADR-003-android-client-stack\|ADR-003]] | Compose Material 3, `minSdk` 29 (adaptive icon needs no PNG fallback) |
| [[../../decisions/ADR-008-distribution-channels\|ADR-008]] | F-Droid / GitHub builds: no proprietary asset, no network font or icon |

Do not violate accepted ADRs without superseding them.

## Scope

### In scope

- `android/app/src/main/res/**` (new drawables, `mipmap-anydpi-v26/`, `values/strings.xml`, colour), `AndroidManifest.xml` (icon attribute), `screening/BlockedCallNotifier.kt` (icon, colour, channel)
- New `android/app/src/main/java/fr/chatondearu/nmcc/ui/brand/` (icons, logo, protection light, illustrations)
- New files in `modules/shared/app/components/` (logo, mark, icon, illustrations); favicon in `modules/app/public/` and `modules/admin/public/` with the head link in each module's `nuxt.config.ts`
- `foam/decisions/ADR-012-brand-identity.md`, `foam/decisions/index.md`, `foam/index.md`, `DESIGN.md` (Brand section)

### Out of scope

- Placing the pieces in screens (#73, #74, #75 to #77, #79 to #82)
- Notification tap target (#75)
- Moving the SVG sources out of `design/prototypes/brand/`

## Technical approach

Source of every path and size: `design/prototypes/brand/README.md` § "Export to `android/`" (the VectorDrawable XML is written there) and `brand.html`.

1. **Launcher**: `res/values/ic_launcher_background.xml`, `res/drawable/ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`, `res/mipmap-anydpi-v26/ic_launcher.xml`; manifest `android:icon="@mipmap/ic_launcher"` (add `android:roundIcon` only if the manifest already has one); delete `res/drawable/ic_launcher.xml`.
2. **Notification**: `res/drawable/ic_stat_nmcc.xml`; `BlockedCallNotifier`: `setSmallIcon(R.drawable.ic_stat_nmcc)`, `setColor` pine. Channel: new id (for example `blocked_calls_silent`), `IMPORTANCE_LOW`; `deleteNotificationChannel` on the old id at channel creation, because the importance of an existing channel cannot be lowered by the app.
3. **Label**: `app_name` → `nomorecallcenter`. Install on an emulator or device, look at the launcher cell, report (PRD open question 1). Do not choose a short label.
4. **Android brand package**: `NmccIcons.kt` (23 `ImageVector`s built from the paths of `icons.svg`: 24 viewport, stroke 2, round caps and joins), `BrandLogo.kt` (mark, wordmark, lockup), `ProtectionLight.kt` (lit / hollow dot with the 320 ms calm transition, static when animations are off), `Illustrations.kt` (4 scenes painted with `MaterialTheme.colorScheme` and the extended brand colours of #69).
5. **Web brand components**: `BrandLogo.vue` (variant light / dark / mono), `BrandMark.vue` (size prop; switches to the small drawing at 24 px and below), `NmccIcon.vue` (`name` prop typed on the 23 names, `aria-hidden` unless `label` is given; one inline sprite rendered once per page), `NmccIllustration.vue`. Colours through `currentColor` and role variables.
6. **Favicon**: `mark-small.svg` as `favicon.svg` in both apps.
7. **Memory**: ADR-012 with the identity and the icon-set decision of PRD-71 (state that it amends report 3.4 point 5 and was confirmed by the maintainer on 2026-12-22); `DESIGN.md` Brand section.

## Tasks

- [x] Adaptive launcher icon; old vector deleted; manifest updated
- [x] Notification small icon, pine tint, silent channel with a new id (`blocked_calls_silent`; `blocked_calls` deleted when the new one is created; a user who had turned the old channel off gets the new one off too)
- [ ] `app_name` is `nomorecallcenter`; the launcher label was not checked on a device (no emulator in the worker session), so PRD open question 1 stays open
- [x] Android: icons, logo, protection light, illustrations (`ui/brand/`, grid in `BrandSheetPreview`)
- [x] Web: logo, mark, icon component and sprite, illustrations, protection light
- [x] Favicons for app and admin
- [x] ADR-012, decisions index, `foam/index.md`, `DESIGN.md` Brand section

Notes for the screen issues (#73, #74, #79):

- `NmccIconSprite` is not mounted yet: the first issue that places an icon adds `<NmccIconSprite />` once to the app root (`app.vue` or the layout). `NmccIcon` warns in dev when the sprite is missing. Both `app.vue` files were left alone here because #70 renames components in them.
- `BrandLogo` has a fourth variant, `auto` (default): the name follows the theme, as in the prototype lockup. `light` and `dark` fix it for a background that does not follow the theme.
- The names and the a11y rule live in `modules/shared/app/utils/brand.ts`, so a test can import them without a Vue compiler.

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| The maintainer answers "no" to the stroke icon set | Logo, launcher and notification work do not depend on it; only `NmccIcons.kt` / `NmccIcon.vue` content changes (Material Symbols outlined paths), same API |
| Hand-converted paths drift from the SVG | A unit test on web compares the sprite's symbol ids with the 23 names; on Android, a preview composable shows the grid for a visual check against `brand.html` |
| No emulator for the label and mask check | State it in the PR; `pnpm android:emulator:daemon` then `pnpm android:design:capture` is the documented path |

## Test plan

- [x] Web: every icon name resolves to a symbol; `NmccIcon` is `aria-hidden` without a label and has `role="img"` with one (`brand.test.ts`; the sprite and the illustrations are compared with `icons.svg`)
- [ ] Android: debug build done; the launcher masks, the themed icon and a blocked-call notification were not looked at on a device (no emulator in the worker session)
- [ ] Light and dark: illustrations use role colours only on both platforms; not captured on a screen

## Verification

- [x] `cd android && ./gradlew :matcher:test :app:assembleDebug` (run as `nix develop -c ./android/gradlew -p android …`)
- [x] `pnpm test`, `pnpm typecheck`, `pnpm build`
- [x] ADR-012 and `DESIGN.md` updated
