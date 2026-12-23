---
title: "feat(site): public landing from the validated prototype"
status: done
priority: P1
updated: 2026-12-23
github_issue: 74
blocked_by: [73, 72]
---

## Goal

Replace the landing of `@nmcc/app` with the validated presentation page: what the product does, how to get the app, what the instance sees, how to host one.

Closes: SITE-01 to SITE-06. Epic #68.

Blocked by: #73, #72

- PRD: [[../prd/PRD-73-public-site-and-invitation|PRD-73]]
- Plan: [[../archive/plans/PLAN-74-public-landing|PLAN-74]]
- Prototype: `design/prototypes/site/01-landing.html`, `design/prototypes/site/assets/site.css`

## Acceptance

- [ ] Sections and French copy of the prototype, in its order; no CTA repeated between header and hero
- [ ] Instance address in a read-only `CopyField`; footer with source, licence, ARCEP attribution, privacy
- [ ] The prototype's "To confirm before this copy ships" list is checked and reported in the PR
- [ ] UnoCSS only, no third-party request, light and dark at 375 / 768 / 1440
- [ ] `pnpm test`, `pnpm typecheck`, `pnpm build`, `pnpm smoke`
