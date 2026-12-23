---
title: "feat(admin): first-run setup page and first administrator account"
status: done
priority: P1
updated: 2026-12-23
github_issue: 86
blocked_by: [70, 73, 79, 85]
---

## Goal

On a new instance the admin leads to a setup page that creates the first administrator account; the `curl` request of the documentation is replaced by the page.

Maintainer decision of 2026-12-22. Closes X-01 (first admin). Epic #68.

Blocked by: #70, #73, #79, #85

- PRD: [[../prd/PRD-85-first-run-admin-setup|PRD-85]]
- Plan: [[../archive/plans/PLAN-86-first-run-admin-setup|PLAN-86]]
- Prototype: `design/prototypes/admin/07-setup.html` (from #85), `admin/01-login.html`, `site/02-join.html`

## Acceptance

- [ ] A public read returns one boolean: the instance needs setup
- [ ] `/setup` creates the first account through the existing sign-up endpoint and opens the console; states of the validated prototype
- [ ] No account: `/login` and protected routes lead to `/setup`; account exists: `/setup` leads to `/login`
- [ ] One shared account-fields component for `/setup` and `/rejoindre`; French refusal messages
- [ ] `doc/deployment.md`, `README.md`, `doc/local-development.md`, `doc/api.md`, `doc/configuration.md` updated
- [ ] `pnpm auth:acceptance`, `pnpm admin:acceptance`, `pnpm test`, `pnpm typecheck`, `pnpm build`, `pnpm ui:parity`
