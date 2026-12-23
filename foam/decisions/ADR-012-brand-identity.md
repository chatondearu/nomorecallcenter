# ADR-012 — Brand identity and icon set

- **Status**: accepted
- **Date**: 2026-12-22
- **Tags**: #design #brand #android

## Context

The product had a colour and no identity. The launcher icon was a plain vector that read as a clock, the blocked-call notification used the system alert triangle on a channel that makes a sound (AND-17), the web had two inline SVG paths and no icon system (report 3.3), and the name was written three ways (X-03).

The maintainer validated one identity on the brand sheet ([`design/prototypes/brand/brand.html`](../../design/prototypes/brand/brand.html)). The design audit had recommended "the same Material Symbols glyphs as Android, inlined as SVG" for web icons ([`REPORT.md`](../design-audit/REPORT.md), part 3.4 point 5). The brand pass replaced the filled Material glyphs with a stroke set in the Android and admin prototypes, and those pages were validated.

## Decision

1. **Mark**: a lowercase "n" with a dot at its top right, on a pine tile. It reads as the initial of the name, as the French "n°" of a phone number, and as an arch with a caller kept outside. At 24 px and below the tile uses the small drawing (larger glyph, heavier stroke).
2. **Wordmark**: `nomorecallcenter`, one lowercase word, hand-built from round-capped strokes. "nomore" is heavy, "callcenter" is light. The Android launcher label is the same word.
3. **Fixed colours**: pine `#1A6352` (the seed), tilleul `#DAEC7A`, paper `#FFFFFF`. They do not follow the theme. They come from the token generator ([[ADR-009-design-system|ADR-009]] decision 4) and are used by the logo and the launcher icon only.
4. **Accent rule**: tilleul is the protection light, lit or hollow. It marks one point per screen (the light, the dot of the logo, the touch of an illustration). It is decoration and never carries a status; Bloqué, Autorisé and En attente keep their roles. No tilleul text on a light background.
5. **Icon set**: the stroke set of [`icons.svg`](../../design/prototypes/brand/icons.svg) (23 icons on a 24 grid, 2 px round strokes, a filled dot as the only solid shape) is the icon set of Android, the admin and the site. A Material Symbols outlined glyph is used only when the set lacks one, and is then drawn to the same rule before the next release. An icon next to a visible label is hidden from assistive tech (AND-24).
6. **Sources**: the SVG files stay in `design/prototypes/brand/`. Product files are derived from them and say so in a header comment: Android `res/` (launcher layers, `ic_stat_nmcc`) and `ui/brand/`, web `@nmcc/shared` components (`BrandLogo`, `BrandMark`, `NmccIcon`, `NmccIconSprite`, `NmccIllustration`, `ProtectionLight`).

Decision 5 amends report 3.4 point 5. It was confirmed by the maintainer on 2026-12-22 ("as recommended, no objection", relayed by the orchestrator).

## Alternatives considered

| Alternative | Why rejected |
| ----------- | ------------ |
| Material Symbols on the three surfaces (report 3.4 point 5) | The validated prototypes use the stroke set; filled glyphs next to a stroke logo read as two systems |
| Material Symbols on the site only | One more set to keep in step for a handful of glyphs |
| Keep the shield as logo, status icon and notification icon | One sign for three meanings; the shield stays as the "protection" status icon only |
| An icon font or a network icon set | F-Droid and GitHub builds carry no proprietary asset and load no network font or icon ([[ADR-008-distribution-channels|ADR-008]]) |

## Consequences

- **Positive**: One mark from the launcher to the browser tab; one icon vocabulary on both platforms; the notification carries the app's mark and is silent.
- **Negative**: A new icon is drawn by hand twice (sprite, then `NmccIcons.kt`). The web tests compare the product sprite and the illustrations with the source SVG; the Android copy is checked by eye in the `BrandSheetPreview` composable.
- **Constraint**: A 16-character launcher label can be cut by a launcher cell. A shorter label is a maintainer decision ([[../prd/PRD-71-brand-identity|PRD-71]], open question 1).

## References

- [[../prd/PRD-71-brand-identity|PRD-71]], [[../archive/plans/PLAN-71-brand-identity|PLAN-71]], issue [#71](https://github.com/chatondearu/nomorecallcenter/issues/71)
- [`design/prototypes/brand/README.md`](../../design/prototypes/brand/README.md), [`design/prototypes/android/09-system.html`](../../design/prototypes/android/09-system.html)
- [[ADR-009-design-system|ADR-009]], [[ADR-003-android-client-stack|ADR-003]], [[ADR-008-distribution-channels|ADR-008]]
- `DESIGN.md`, section "Brand"
