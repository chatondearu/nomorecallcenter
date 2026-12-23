---
title: "feat(android): propose a blocked call or a block rule to the shared list"
status: done
priority: P2
updated: 2026-12-23
github_issue: 78
blocked_by: [77]
---

## Goal

A member can propose a blocked number (journal entry sheet) or a block rule (rule row menu) to the shared list. Block only.

Closes: audit decision 3. Epic #68.

Blocked by: #77

- PRD: [[../prd/PRD-72-shared-list-proposal-and-recorded-reveal|PRD-72]]
- Plan: [[../archive/plans/PLAN-78-android-propose-to-shared-list|PLAN-78]]
- Prototype: `design/prototypes/android/03-journal.html`, `04-rules.html`

## Acceptance

- [ ] Action shown for a blocked call and a block rule only
- [ ] Disabled with an explanation when no instance is connected
- [ ] Snackbar naming the number or pattern; the proposal appears in the admin queue
- [ ] `cd android && ./gradlew :matcher:test :app:assembleDebug`
