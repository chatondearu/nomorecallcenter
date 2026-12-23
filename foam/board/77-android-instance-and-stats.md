---
title: "feat(android): instance sign-in and statistics"
status: done
priority: P1
updated: 2026-12-23
github_issue: 77
blocked_by: [76]
---

## Goal

Third Android slice: sign-in with four French error messages and a session-derived status, a link for people who hold an invitation, statistics that show only the selected scope's numbers.

Closes: AND-05, 07 (stats), 09 (sign-in), 12, 21 (stats), 22, 23, X-01 (app link). Epic #68.

Blocked by: #76

- PRD: [[../prd/PRD-75-android-screens|PRD-75]]
- Plan: [[../archive/plans/PLAN-77-android-instance-and-stats|PLAN-77]]
- Prototype: `design/prototypes/android/08-instance.html`, `06-stats.html`

## Acceptance

- [ ] Four sign-in messages on the field they concern; e-mail stored after `me()`; "Connecté" from the session
- [ ] App bar with back, small busy indicator, right keyboards, password toggle, "J'ai une invitation"
- [ ] Stats scopes segmented; remote scopes disabled without a session, skeleton while loading, never device numbers
- [ ] Proportional bars with counts; one empty state
- [ ] `cd android && ./gradlew :matcher:test :app:assembleDebug`
