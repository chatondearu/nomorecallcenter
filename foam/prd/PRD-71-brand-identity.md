# PRD-71 — Brand identity

- **Status**: approved
- **GitHub**: [#71](https://github.com/chatondearu/nomorecallcenter/issues/71) · epic [#68](https://github.com/chatondearu/nomorecallcenter/issues/68)
- **Date**: 2026-12-22
- **Tags**: #design #brand #android #product

## Problem

The product has no identity beyond a colour. The launcher icon is a plain vector that reads as a clock, not an adaptive icon. The "Appel bloqué" notification uses the system alert triangle and a channel that makes a sound, while the setting promises silence (AND-17). The web has two inline SVG paths and no icon system (report 3.3). The product name is written three ways (X-03).

The maintainer validated one identity on the brand sheet ([`brand.html`](../../design/prototypes/brand/brand.html)): a lowercase "n" with a dot on a pine tile, a hand-built wordmark `nomorecallcenter`, a tilleul accent that is the protection light, a stroke icon set and four illustrations.

## Goals

- [ ] The logo, the launcher icon and the notification icon are in the product.
- [ ] One icon set and one set of illustrations serve Android, the admin and the site.
- [ ] The blocked-call notification is silent and carries the app's mark.

## Non-goals

- Using the logo, icons and illustrations on each screen (PRD-73, PRD-75, PRD-79 place them).
- Tapping the notification to open the journal (issue #75, the journal does not exist yet).
- A marketing kit, social images, store listing assets.
- Animated logo beyond the "protection light" transition already specified on the sheet.

## Decision carried by this PRD: the icon set

The audit recommended "the same Material Symbols glyphs as Android, inlined as SVG" on the web (report 3.4 point 5). The brand pass replaced the filled Material glyphs with a stroke set in the Android and admin prototypes, and the maintainer validated those pages.

**Decision**: the stroke set of [`icons.svg`](../../design/prototypes/brand/icons.svg) (23 icons on a 24 grid, 2 px round strokes, the dot as only filled shape) is the icon set of all three surfaces, the site included. A Material Symbols outlined glyph is used only when the set lacks one, and is then drawn to the same rule before the next release.

This amends report 3.4 point 5. It is recorded as ADR-012 by issue #71. **Assumption**: it follows from the validation of the prototypes; the maintainer was asked to confirm on 2026-12-22. If the answer is no, the fallback is Material Symbols outlined everywhere and the 23 drawings are dropped.

## Users & scenarios

| Persona | Scenario |
| ------- | -------- |
| Member | Finds the app in the launcher by its mark, in the three launcher masks and as a themed icon on Android 13+. |
| Member | Receives a blocked-call notification that makes no sound and shows the app's mark. |
| Instance admin | Sees the same mark in the browser tab, the sidebar and the sign-in page. |
| Contributor | Places an icon by name on either platform without drawing it again. |

## Requirements

### Functional — Android

- [ ] Adaptive icon per [`brand/README.md`](../../design/prototypes/brand/README.md) § Export to `android/`: background colour, foreground and monochrome vector drawables, `mipmap-anydpi-v26/ic_launcher.xml`, manifest `android:icon="@mipmap/ic_launcher"`, old `drawable/ic_launcher.xml` deleted. `minSdk` is 29, so no PNG fallback.
- [ ] `drawable/ic_stat_nmcc.xml`; `BlockedCallNotifier` uses it with the pine colour.
- [ ] Notification channel importance is low. Android does not let an app lower an existing channel, so the channel gets a new id and the old one is deleted at start.
- [ ] `app_name` = `nomorecallcenter`.
- [ ] The 23 icons as `ImageVector`s in one Kotlin file; composables for the logo lockup, the mark, the protection light (lit, hollow) and the four illustrations, painted with theme roles so they follow light and dark.

### Functional — web

- [ ] In `@nmcc/shared`: logo (light, dark, one colour through `currentColor`), mark, small mark, an icon component over the 23 glyphs (decorative by default, a label when it stands alone), the four illustrations.
- [ ] Favicon from `mark-small.svg` in `@nmcc/app` and `@nmcc/admin`.

### Functional — memory

- [ ] ADR-012 "Brand identity and icon set": mark, wordmark, fixed colours, accent rule (decoration only, never a status), the icon-set decision above.
- [ ] `DESIGN.md` gains a Brand section (assets, clear space, minimum sizes, what not to do, voice) taken from the sheet.

### Non-functional

- [ ] Fixed brand colours (`#1A6352`, tilleul, white) come from the generated tokens of #69; no other colour literal.
- [ ] Icons next to a visible label are hidden from assistive tech (AND-24 rule, applied on both platforms).
- [ ] The SVG sources stay in `design/prototypes/brand/`; product files are derived from them and say so in a header comment.

## Related project memory

- ADRs: [[../decisions/ADR-009-design-system|ADR-009]], [[../decisions/ADR-003-android-client-stack|ADR-003]], [[../decisions/ADR-008-distribution-channels|ADR-008]]
- Audit: [`REPORT.md`](../design-audit/REPORT.md) AND-17, X-03, taste notes after AND-25, part 3.3 row "Icons", 3.4 point 5
- Prototypes: [`brand/brand.html`](../../design/prototypes/brand/brand.html), [`brand/README.md`](../../design/prototypes/brand/README.md), [`android/09-system.html`](../../design/prototypes/android/09-system.html)
- Depends on: [[PRD-69-design-tokens-and-web-kit|PRD-69]] (accent and brand colours)

## Open questions

1. Launcher label: `nomorecallcenter` is 16 characters and a launcher cell may cut it ([`09-system.html`](../../design/prototypes/android/09-system.html)). Issue #71 checks it on a device or emulator and reports. If the cut is unacceptable, the short label is a maintainer decision; the worker does not pick one.
2. Icon-set confirmation (see above).

## Success metrics

- The launcher shows the mark in circle, squircle and rounded-square masks and as a themed icon.
- A blocked call with notifications on produces no sound and no vibration.
- No screen of the product draws an icon that is not in the set or its documented fallback.

## Implementation pointer

- [[../plans/PLAN-71-brand-identity|PLAN-71]]
