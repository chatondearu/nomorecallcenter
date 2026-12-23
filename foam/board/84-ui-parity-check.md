---
title: "test(design): automated UI parity check between Android and web"
status: done
priority: P0
updated: 2026-12-23
github_issue: 84
blocked_by: [69, 70]
---

## Goal

One script and one CI workflow prove that Android and web render the same design: equal tokens, equal colour roles on button, chip, card and banner, and captures of registered screens next to their prototype.

Maintainer decision of 2026-12-22. Closes the recurrence of X-02 and ADM-01. Epic #68.

Blocked by: #69, #70

Blocks: #75 and #79, and through them every Android and admin slice.

- PRD: [[../prd/PRD-84-ui-parity-check|PRD-84]]
- Plan: [[../archive/plans/PLAN-84-ui-parity-check|PLAN-84]]
- Prototype: `design/prototypes/index.html` (Tokens, Kit), `design/prototypes/assets/kit.css`

## Acceptance

- [ ] `pnpm ui:parity:tokens`: JSON = web preset output = Android theme, light and dark, status, accent, brand; a hand edit on either side fails with the role named
- [ ] `design/tokens/component-roles.json` and `pnpm ui:parity:components` for button, chip, card, banner on both platforms
- [ ] `design/parity.json` and `pnpm ui:parity:captures`: side-by-side sheets; fails on capture errors only; `/login` registered
- [ ] `.github/workflows/ui-parity.yml` runs on pull requests and `main`; layers 1 and 2 gate
- [ ] ADR written; `AGENTS.md` verify line; the PR names the required status check the maintainer has to enable
- [ ] `pnpm test`, `pnpm typecheck`, `pnpm build`, `pnpm ui:parity`, `cd android && ./gradlew :matcher:test :app:testDebugUnitTest :app:assembleDebug`
