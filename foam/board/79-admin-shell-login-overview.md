---
title: "feat(admin): shell, sign-in and overview"
status: done
priority: P1
updated: 2026-12-23
github_issue: 79
blocked_by: [70, 71, 84]
---

## Goal

First admin slice: shell, sign-in and overview rebuilt on the kit, plus the French error mapping the other admin pages reuse.

Closes: ADM-08, 10, 12, 13; adopts the ADM-01 and ADM-05 fixes on `/login`. Epic #68.

Blocked by: #70, #71, #84 (the issue body still lists #70 and #71 only; #84 was added by the maintainer's parity decision of 2026-12-22)

- PRD: [[../prd/PRD-79-admin-console|PRD-79]]
- Plan: [[../archive/plans/PLAN-79-admin-shell-login-overview|PLAN-79]]
- Prototype: `design/prototypes/admin/01-login.html`, `02-overview.html`

## Acceptance

- [ ] Shell with logo, kit nav items, 44 px targets, per-page titles, French error page
- [ ] Sign-in on kit Field and Button with idle, busy, error states
- [ ] Overview: queue card first, "Appels" table, update time, stale banner on a failed poll
- [ ] API failures shown as French sentences
- [ ] `pnpm admin:acceptance`, `pnpm test`, `pnpm typecheck`, `pnpm build`
- [ ] `pnpm ui:parity` passes with `/` registered
