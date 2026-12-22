# ADR-013 — UI parity gate between Android and web

- **Status**: accepted
- **Date**: 2026-12-22
- **GitHub**: [#84](https://github.com/chatondearu/nomorecallcenter/issues/84) · [[../prd/PRD-84-ui-parity-check|PRD-84]]

## Context

Android and web ended on two palettes (audit X-02) and a component used a role pair that no
test read (ADM-01). [[ADR-009-design-system|ADR-009]] gives one token source and two
expressions; nothing proved that both platforms use it.

## Decision

1. **Tokens gate.** Every colour role in `design/tokens/md3-colors.json` (light, dark, brand)
   equals what the UnoCSS preset emits and what `Theme.kt` builds. Exceptions live in the
   test's allowlist with a reason.
2. **Components gate.** `design/tokens/component-roles.json` declares container, content and
   outline roles for button, chip, card and banner. Web reads computed colours from a specimen
   page that exists only under `NMCC_UI_PARITY=1`; Android draws the entries on the JVM
   (Robolectric, no emulator). Geometry is not compared.
3. **Captures report.** `design/parity.json` pairs product screens with prototype pages. The job
   fails on a missing capture, a script error, horizontal overflow or a target under 44 px below
   `md`. Pixels do not gate: a prototype is hand-written HTML, so fonts, anti-aliasing, data and
   system bars differ.

`pnpm ui:parity` runs the three; `.github/workflows/ui-parity.yml` runs them on pull requests
and `main`. Android and admin slices register their screens and merge only with `gate` green.

## Limits

- The Android specimen draws stock Material 3 components under `NmccTheme`, not the product
  screens: a screen that overrides a colour is not caught here.
- Card and banner have no kit component on every platform, so their specimens set the roles
  themselves and prove the theme wiring only.
