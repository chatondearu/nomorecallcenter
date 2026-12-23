---
title: "feat(design): prototype the first-run admin setup and account creation screens"
status: done
priority: P1
updated: 2026-12-23
github_issue: 85
---

## Goal

Prototype the first-run setup page of the admin and the "instance without an account" state of sign-in, with the account fields of the invitation page, for the maintainer to validate before #86.

Maintainer decision of 2026-12-22. Closes the design part of X-01 (first admin). Epic #68.

- PRD: [[../prd/PRD-85-first-run-admin-setup|PRD-85]]
- Plan: [[../archive/plans/PLAN-85-first-run-setup-prototype|PLAN-85]]
- Prototype: new `design/prototypes/admin/07-setup.html`; references `admin/01-login.html`, `site/02-join.html`

## Acceptance

- [ ] `admin/07-setup.html` with seven states (form, busy, address refused, password too short, unreachable, done, already set up), light and dark, 1440 and 375
- [ ] `admin/01-login.html` has the "instance without an account" state; hub entry added
- [ ] Account fields identical to `site/02-join.html`, or the difference is justified
- [ ] `node design/prototypes/admin/capture.mjs` reports no script error, no overflow, no control under 44 px at 375
- [ ] No product code; the PR lists the open questions of PRD-85 and waits for the maintainer
