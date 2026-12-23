---
title: "feat(site): invitation redemption page and flow (X-01)"
status: done
priority: P0
updated: 2026-12-23
github_issue: 73
blocked_by: [70, 71]
---

## Goal

An invitation link opens `/rejoindre?invitation=<token>` on the instance, where the invited person creates their account and gets the next steps.

Closes: X-01 (page, invitation read, link), audit decision 2. Epic #68.

Blocked by: #70, #71

- PRD: [[../prd/PRD-73-public-site-and-invitation|PRD-73]]
- Plan: [[../archive/plans/PLAN-73-invitation-redemption|PLAN-73]]
- Prototype: `design/prototypes/site/02-join.html`

## Acceptance

- [x] `/rejoindre` renders form, "n'est plus valable" and "Compte créé" states ("Compte créé" not exercised in a browser)
- [x] Read endpoint returns bound e-mail and expiry for a valid token, one 404 otherwise
- [x] `POST /api/invites` returns the `/rejoindre?invitation=` link
- [x] Page is `noindex`, sends no referrer, loads nothing from a third party (third-party requests not measured in a browser)
- [x] `pnpm auth:acceptance` covers create, read, sign up, read again; `pnpm test`, `pnpm typecheck`, `pnpm build`
