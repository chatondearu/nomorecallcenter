---
title: "feat(lists): named block lists the instance admin switches on or off"
status: done
priority: P1
updated: 2026-12-24
github_issue: 133
blocked_by: [132]
---

## Goal

Named lists the instance admin switches on or off for everyone.

Blocked by: #132

- PRD: [[../prd/PRD-132-block-lists|PRD-132]]
- Plan: [[../archive/plans/PLAN-133-named-block-lists]]

## Acceptance

- [ ] Existing entries are migrated into named lists
- [ ] Admin page lists and toggles; members get 403
- [ ] Sync returns only active entries of enabled lists, bundled twins included on phones
- [ ] A seed run keeps the admin's choice and never takes over a proposal
- [ ] An instance without named lists leaves the bundle in place
