# PRD-84 — UI parity check between Android and web

- **Status**: approved
- **GitHub**: [#84](https://github.com/chatondearu/nomorecallcenter/issues/84) · epic [#68](https://github.com/chatondearu/nomorecallcenter/issues/68)
- **Date**: 2026-12-22
- **Tags**: #design #test #ci

## Problem

The audit's second cross-surface finding (**X-02**, High) is that Android and web ended on two palettes: Android on the retired Stitch snapshot, web on the generated tonal-spot scheme. Nothing compared them. The Blocker **ADM-01** is the same kind of defect one level up: a component used a role pair that no test read.

[[PRD-69-design-tokens-and-web-kit|PRD-69]] generates both palettes from one source and checks that the generated files are not stale. That does not prove that the web preset and the Android theme use the values, nor that a button is drawn with the same roles on both platforms, nor that a screen still looks like the page the maintainer validated.

The repository has no CI workflow that runs a test: `.github/workflows/` holds `oci.yml` only.

**Maintainer decision, 2026-12-22** (relayed by the orchestrator, after the first planning PR): add a UI-parity test issue to the epic: an automated check that Android and web render the same design: generated tokens parity (`md3-colors.json`, Android `Color.kt` and theme, UnoCSS preset; light and dark; brand accent), key components (button, chip, card, banner) and screen captures against the prototypes where feasible; wired into pnpm scripts and CI; Android and admin slices merge only when it passes.

## Goals

- [ ] A token that differs between the JSON, the web preset and the Android theme fails a script and CI.
- [ ] A key component drawn with another role on one platform fails a script and CI.
- [ ] A reviewer sees each registered product screen next to its prototype without running anything.
- [ ] Android and admin slices cannot be picked up before the check exists, and their PRs run it.

## Non-goals

- A pixel-diff threshold as a merge gate (see "What 'same design' means").
- An Android emulator in CI.
- Comparing geometry across platforms: the web density profile (40 px controls, 8 px radius) and Android's stock Material 3 sizes differ by decision (ADR-009, report 3.4).
- Visual regression of the product against its own earlier captures.
- The site pages: `/` and `/rejoindre` are not blocked by this issue.

## What "same design" means here

The direction is "MD3 foundation, two expressions". The check follows it:

| Layer | Compared | Gate |
| ----- | -------- | ---- |
| 1. Tokens | Every colour role, light and dark, status, accent and brand: JSON = web preset output = Android theme | Yes |
| 2. Key components | Role of container, content and outline for button, chip, card, banner, on both platforms, against one contract file | Yes |
| 3. Captures | Registered product screens next to their prototype page, same viewport and theme | Capture errors only |

Layer 3 does not gate on pixels. A prototype is hand-written HTML; the product is Nuxt or Compose. Fonts, anti-aliasing, seeded data and system bars differ, so a threshold would either pass anything or fail for reasons unrelated to design. The job fails on what a capture can prove (the capture exists, no script error, no horizontal overflow, no touch target under 44 px below `md`) and hands the side-by-side sheet to the reviewer.

## Assumptions

Taken to keep the epic moving; none changes what the maintainer asked for. Each is stated in the issue.

1. Layer 3 is a report with error checks, not a pixel gate ("where feasible" in the decision).
2. The Android component layer runs on the JVM (screenshot test without emulator). It adds test-only dependencies to `android/app`.
3. "Merge only when it passes" is enforced twice: by `Blocked by` on the cards (#75 and #79, hence every Android and admin slice), and by a required status check. The second is a repository setting only the maintainer can change; the issue reports it as the one manual step.
4. The web kit gains `Banner` and `Chip` components in #70: they are in the validated hub ("StatusPill · Chip · Segmented · Switch", "PageHeader · Tabs · Banner") and the contract needs them on both platforms.

## Users & scenarios

| Persona | Scenario |
| ------- | -------- |
| Worker on an Android slice | Changes a chip to `tertiaryContainer`; `pnpm ui:parity:components` names the chip, the state, the expected role and the colour found. |
| Worker on the tokens | Edits the seed; regenerates; the token layer passes because the three outputs moved together. Edits `Theme.kt` by hand; it fails. |
| Maintainer reviewing an admin slice | Opens the CI artefact: `/proposals` at 1440 and 375, light and dark, next to `admin/03-moderation.html`. |
| Maintainer | Sees a red check on a PR that breaks parity; the PR cannot merge. |

## Requirements

### Functional

- [ ] `pnpm ui:parity:tokens`: reads `design/tokens/md3-colors.json`; resolves the UnoCSS preset to CSS and reads the role variables for light and for the dark media block; runs the Android unit test that compares the `ColorScheme` objects and the extended colours of `Theme.kt` with the same JSON. Reports role, expected and found. A role missing on one side fails unless listed in an allowlist with its reason.
- [ ] `design/tokens/component-roles.json`: for `button.filled`, `button.tonal`, `chip.selected`, `chip.unselected`, `card`, `banner.watch`, `banner.error`: container, content and outline role. It becomes the list the kit's role-pair test (#69, #70) reads, so there is one declaration.
- [ ] `pnpm ui:parity:components`: web, Playwright opens a specimen page that renders each entry with a `data-parity` name and reads computed colours; Android, a JVM screenshot test renders the same entries and reads the colours. Light and dark. Contrast of each content / container pair is at least 4.5:1 (3:1 for outline).
- [ ] `design/parity.json`: pairs `{ surface, route or screen, prototype page, prototype state }`. `pnpm ui:parity:captures` captures both sides and writes a side-by-side sheet under `design/shots/parity/` (git-ignored).
- [ ] `pnpm ui:parity` runs the three; `pnpm test` runs layer 1.
- [ ] `.github/workflows/ui-parity.yml`: pull requests and `main`; one gate job for layers 1 and 2; one capture job that uploads the sheet.
- [ ] Each Android and admin slice registers its screens in `design/parity.json` and lists `pnpm ui:parity` in its verification.

### Non-functional

- [ ] Layers 1 and 2 need no database, no emulator and no network beyond dependency install.
- [ ] The gate job finishes in a few minutes; the capture job may be slower and does not block on pixels.
- [ ] Failure output names the role or component, the platform, the theme, the expected and the found value.
- [ ] No second token source: the check reads the generated JSON, never a copy.

## Related project memory

- ADRs: [[../decisions/ADR-009-design-system|ADR-009]] (decision 4 and amendment 2026-12-21), [[../decisions/ADR-003-android-client-stack|ADR-003]]; #84 records the gate in a new ADR (next free number after the one #71 takes)
- Audit: [`REPORT.md`](../design-audit/REPORT.md) X-02, X-05, ADM-01, part 3.4; [`STEP0.md`](../design-audit/STEP0.md) role-pair table
- Prototypes: [`design/prototypes/index.html`](../../design/prototypes/index.html) (Tokens, Kit), [`assets/kit.css`](../../design/prototypes/assets/kit.css)
- Depends on: [[PRD-69-design-tokens-and-web-kit|PRD-69]] (#69 generator, #70 kit)
- Blocks: [[PRD-75-android-screens|PRD-75]], [[PRD-79-admin-console|PRD-79]], [[PRD-85-first-run-admin-setup|PRD-85]] (#86)

## Open questions

1. Should a capture difference ever gate a merge? This PRD says no (assumption 1). If yes, the per-pair tolerance goes in `design/parity.json`.
2. Required status check: the maintainer enables it once the workflow has run on `main`.

## Success metrics

- Changing one hex in `Theme.kt` or in the preset output turns CI red with the role named.
- No Android or admin slice merges with a red `ui-parity` gate.
- Every screen of PRD-75 and PRD-79 has a pair in `design/parity.json` when its slice merges.

## Implementation pointer

- [[../archive/plans/PLAN-84-ui-parity-check|PLAN-84]]
