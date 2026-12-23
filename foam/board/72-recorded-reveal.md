---
title: "feat(api): record every admin number reveal (ADR-011)"
status: done
priority: P1
updated: 2026-12-23
github_issue: 72
---

## Goal

The reveal endpoint writes one record per reveal in the same transaction as the read and fails closed; the admin feed exposes the latest reveal of each event.

Closes: ADM-06 (server part), audit decision 5. Epic #68.

The five points ADR-011 left open are settled in PRD-72 and were confirmed by the maintainer on 2026-12-22.

- PRD: [[../prd/PRD-72-shared-list-proposal-and-recorded-reveal|PRD-72]]
- Plan: [[../archive/plans/PLAN-72-recorded-reveal|PLAN-72]]
- Prototype: `design/prototypes/admin/05-events.html`

## Acceptance

- [x] `POST /api/admin/events/:id/reveal` writes a `number_reveals` row and returns the number in one transaction; no number when the insert fails
- [x] Feed returns `reveal: { at, by } | null` per event
- [x] Records purged after 12 months; no clear number in the record
- [x] `pnpm smoke`, `pnpm stats:acceptance`, `pnpm test`, `pnpm typecheck`
