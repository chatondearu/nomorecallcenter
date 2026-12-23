---
title: "feat(admin): members and invitations"
status: done
priority: P1
updated: 2026-12-23
github_issue: 81
blocked_by: [79, 73]
---

## Goal

The "Membres et invitations" page lists members and invitations, shows the `/rejoindre` link of a created invitation and keeps it reachable, and revokes an unused invitation.

Closes: ADM-04, X-01 (admin part), ADM-09 (this page). Epic #68.

Blocked by: #79, #73

- PRD: [[../prd/PRD-79-admin-console|PRD-79]]
- Plan: [[../archive/plans/PLAN-81-admin-members-and-invitations|PLAN-81]]
- Prototype: `design/prototypes/admin/04-members.html`

## Acceptance

- [ ] Members table and invitations table with state, "Copier le lien", "Révoquer" behind a dialog
- [ ] Created invitation shows its link in a `CopyField` and stays in the table after leaving the page
- [ ] A revoked invitation no longer opens `/rejoindre`
- [ ] Three admin-only endpoints: members list, invitations list, revoke
- [ ] `pnpm auth:acceptance`, `pnpm admin:acceptance`, `pnpm test`, `pnpm typecheck`, `pnpm build`
