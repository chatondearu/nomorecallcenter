---
title: "feat(ui): build the web kit on Reka UI with the web density profile"
status: done
priority: P0
updated: 2026-12-23
github_issue: 70
blocked_by: [69]
---

## Goal

Build the web kit in `@nmcc/shared`: components on Reka UI, web density profile, MD3 type roles as Uno shortcuts, self-hosted fonts.

Closes: ADM-05, ADM-09 (component), ADM-11 (component), X-06 (Toast), SITE-03 (CopyField). Epic #68.

Blocked by: #69

- PRD: [[../prd/PRD-69-design-tokens-and-web-kit|PRD-69]]
- Plan: [[../archive/plans/PLAN-70-web-kit|PLAN-70]]
- Prototype: `design/prototypes/index.html` (Kit › Expression web), `design/prototypes/assets/kit.css`

## Acceptance

- [x] The kit components of the issue, plus Banner and Chip (needed by the parity contract of #84), exist with the states of the hub specimens; Dialog, Toast and Tabs are on `reka-ui`
- [x] Controls 40 px / 8 px radius, 44 px minimum touch target, type-role shortcuts
- [x] No request to a font CDN
- [x] Existing pages still compile; `pnpm test`, `pnpm typecheck`, `pnpm build`
