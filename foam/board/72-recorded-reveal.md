---
title: "feat(api): record every admin number reveal (ADR-011)"
status: backlog
priority: P1
updated: 2026-12-22
github_issue: 72
---

## Goal

The reveal endpoint writes one record per reveal in the same transaction as the read and fails closed; the admin feed exposes the latest reveal of each event.

Closes: ADM-06 (server part), audit decision 5. Epic #68.

Status is `backlog`, not `ready`: PRD-72 settles the five points ADR-011 left open with recommended answers that the maintainer has not confirmed yet (asked 2026-12-22). Move to `ready` once PRD-72 is `approved`.

- PRD: [[../prd/PRD-72-shared-list-proposal-and-recorded-reveal|PRD-72]]
- Plan: [[../plans/PLAN-72-recorded-reveal|PLAN-72]]
- Prototype: `design/prototypes/admin/05-events.html`

## Acceptance

- [ ] `POST /api/admin/events/:id/reveal` writes a `number_reveals` row and returns the number in one transaction; no number when the insert fails
- [ ] Feed returns `reveal: { at, by } | null` per event
- [ ] Records purged after 12 months; no clear number in the record
- [ ] `pnpm smoke`, `pnpm stats:acceptance`, `pnpm test`, `pnpm typecheck`
