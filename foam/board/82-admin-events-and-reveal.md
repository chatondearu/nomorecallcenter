---
title: "feat(admin): events table with recorded reveal"
status: done
priority: P1
updated: 2026-12-23
github_issue: 82
blocked_by: [79, 72]
---

## Goal

The events feed becomes a table with stable rows, filters, and a reveal that states before the action that it is recorded and marks the revealed number.

Closes: ADM-06, 07, 09 (this page), 14 (events); ADR-011 decisions 2 and 3. Epic #68.

Blocked by: #79, #72

- PRD: [[../prd/PRD-79-admin-console|PRD-79]]
- Plan: [[../archive/plans/PLAN-82-admin-events-and-reveal|PLAN-82]]
- Prototype: `design/prototypes/admin/05-events.html`

## Acceptance

- [ ] Table: time, member e-mail, prefix, status pill, short hash, action
- [ ] New events wait behind a banner; rows do not move under the pointer
- [ ] Reveal dialog names the event and says it is recorded; revealed row shows "Révélé · consigné" and "Masquer"
- [ ] Filters by status and member with count and clear
- [ ] `pnpm stats:acceptance`, `pnpm admin:acceptance`, `pnpm test`, `pnpm typecheck`, `pnpm build`
