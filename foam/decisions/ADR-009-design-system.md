# ADR-009 — Design system (MD3 web + Android)

- **Status**: accepted
- **Date**: 2026-10-14
- **Tags**: #design #md3 #nuxt #android #explore

## Context

Explore map lacked a UI system. Stitch (Google Labs) produced a first MD3-oriented pack (colors, screens for app / site / admin) with useful structure but **cross-page component drift** and some **product-inaccurate** copy (offline SQLite, federation, etc.).

## Decision

1. **Canonical brief**: root [`DESIGN.md`](../../DESIGN.md) + [`design/tokens/md3-colors.json`](../../design/tokens/md3-colors.json).
2. **Seed**: `#1A6352` (forest pine), MD3 tonal pipeline (BAJO-like `material-color-utilities` in shared UnoCSS layer).
3. **Web**: Nuxt shared layer · UnoCSS only · Reka UI first · Histoire catalog (isolated).
4. **Android**: Compose Material 3; same role names; export tokens at build time from the shared seed/JSON.
5. **Typography**: Roboto / Roboto Flex — **not** Stitch’s Inter.
6. **Stitch export**: kept under `design/stitch-reference/` as **IA/reference only** — never the implementation source of truth.
7. **Agent guardrails**: `.cursor/rules/design-system.mdc`.

## Amendments

### 2026-12-21 — Generated palette is canonical (design audit, decision 1)

Decision 2 gains: the **`SchemeTonalSpot` output generated from the seed `#1A6352`** is the canonical palette, light and dark, on every surface. The Stitch light snapshot is retired: the `light` block of `design/tokens/md3-colors.json` and the values hand-copied into Android's `Color.kt` are no longer a source of truth.

- Why: web and Android rendered different colours under the same role names (audit finding X-02). The web already generated its roles from the seed; Android used the snapshot, whose `primary` and `primaryContainer` are not tonal-spot tones.
- What changes for a reader: `primary` is `#0f6b57` (was `#004a3c` on Android), `primaryContainer` is a light container in the light theme. The brand's deep-pine moment (active protection card, filled buttons) uses **`primary`**, not `primaryContainer`. PRD-31's success metric "primary `#004a3c`" now reads "primary generated from seed `#1A6352`".
- Current generated values: [`design/prototypes/assets/tokens.css`](../../design/prototypes/assets/tokens.css).
- Decision 4 was still to build at that date; see the next amendment.

Source: [`foam/design-audit/REPORT.md`](../design-audit/REPORT.md) part 3.4 point 1 and part 4 decision 1; figures in [`foam/design-audit/STEP0.md`](../design-audit/STEP0.md).

### 2026-12-22 — Decision 4 is built (#69)

One generator, [`design/tokens/generate.mjs`](../../design/tokens/generate.mjs), is the only producer of colour roles. It reads the hand-edited [`design/tokens/source.json`](../../design/tokens/source.json) and writes `design/tokens/md3-colors.json` (read by the web preset), Android `ui/theme/Color.kt` and the prototype `tokens.css`.

- The export is a checked-in file, not a Gradle build step: the Android build needs no Node. `pnpm tokens:check` fails on a stale file and runs with the `@nmcc/shared` tests.
- The JSON no longer holds the Stitch `light` snapshot or the `semantic` block. Status (`blocked`, `allowed`, `watch`) and accent are MD3 custom colours with four roles each, light and dark.
- Dark theme follows the OS on both platforms. The static web aliases `bg-primary`, `text-error` and the like now resolve to the role variable, so they follow the dark scheme too.
- The generator replaces `design/prototypes/generate-tokens.mjs`, which earlier documents name.

Plan: [[../archive/plans/PLAN-69-design-tokens|PLAN-69]].

### 2026-12-22 — Web density profile and web kit (design audit, decision 4; #70)

New point 8: **the web uses the MD3 roles at a web-native density, the "calm console"**. Android keeps stock Material 3 sizes; geometry is not compared across the two.

- Controls (button, field, nav item) are 40 px high with an 8 px radius; cards 12 px; pills only for chips and status; 44 px minimum touch target below 768 px. Body text is 14 / 20 in the admin and 16 / 24 under the `site` class of the public site.
- MD3 type roles are Uno shortcuts (`text-title-lg`, `text-body-md`, …); numbers, prefixes and hashes use tabular figures (`num`). Values live in `modules/shared/unocss/preset.ts`.
- Decision 3 is applied: `reka-ui` is installed, and Dialog, Toast and Tabs of the kit are built on its primitives. Histoire is still not installed; the prototype hub is the specimen sheet.
- Decision 5 gains: Roboto Flex and Roboto Mono are served by the instance, from the `@fontsource-variable` packages bundled by the shared layer. The Google Fonts provider and the `preconnect` links are removed: a page makes no request to a font CDN.
- Why: mobile-sized controls (48 px pill buttons, card rows) did not suit a dense, long-use admin console (audit part 3.2), and the font CDN leaked visitor addresses and failed on a LAN-only instance (audit part 3.1).

Plan: [[../archive/plans/PLAN-70-web-kit|PLAN-70]]. Brief: [`DESIGN.md`](../../DESIGN.md) §§ Typography, Layout & shape, Components, Glossary.

## Alternatives considered

| Alternative | Why rejected |
| ----------- | ------------ |
| Implement by copying Stitch HTML | Inconsistent components across pages |
| Inter everywhere | Conflicts with project anti-default-stack preference; Android MD3 is Roboto-native |
| Separate unrelated palettes per surface | Breaks brand coherence app/site/admin |

## Consequences

- **Positive**: One token language; agents have explicit rules; Stitch inspiration preserved.
- **Negative**: Need a small token→Android export step when the monorepo lands.
- **Constraint**: UI PRs that introduce raw hex or extra CSS files need justification in the PR.

## References

- [Decide: Design system MD3 web + Android alignment](https://github.com/chatondearu/nomorecallcenter/issues/12)
- Stitch pack: `design/stitch-reference/`
- [[ADR-003-android-client-stack|ADR-003]], [[ADR-004-backend-stack|ADR-004]]
