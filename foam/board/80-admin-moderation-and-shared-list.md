---
title: "feat(admin): moderation with evidence and the shared list page"
status: in-review
priority: P1
updated: 2026-12-23
github_issue: 80
blocked_by: [79]
---

## Goal

A moderator decides with evidence and can undo: queue with proposer and matches, approve dialog naming the effect, undo toast, history tab, and a "Liste partagée" page to remove an approved pattern.

Closes: ADM-02, 03, 09, 11, 14 (moderation). Epic #68.

Blocked by: #79

- PRD: [[../prd/PRD-79-admin-console|PRD-79]]
- Plan: [[../plans/PLAN-80-admin-moderation-and-shared-list|PLAN-80]]
- Prototype: `design/prototypes/admin/03-moderation.html`, `06-shared-list.html`

## Acceptance

- [ ] Queue rows show proposer, proposer count, matching calls, match type in words and coverage
- [ ] Approve behind a dialog with a broad-prefix warning; reject one click; both undoable from a toast
- [ ] "Traitées" tab; page polls; no `window.confirm`
- [ ] "Liste partagée" page lists and removes entries from proposals; removal reaches phones
- [ ] `pnpm rules:acceptance`, `pnpm lists:acceptance`, `pnpm admin:acceptance`, `pnpm test`, `pnpm typecheck`, `pnpm build`
