---
title: "feat(android): rules list and rule form"
status: done
priority: P1
updated: 2026-12-23
github_issue: 76
blocked_by: [75]
---

## Goal

Second Android slice: every personal rule listed with its lifecycle and a row menu, the shared list in its own tab, rule creation in a full-screen form.

Closes: AND-03, 07, 08, 09 (form), 10, 11 (rules), 20, 21 (rules). Epic #68.

Blocked by: #75

- PRD: [[../prd/PRD-75-android-screens|PRD-75]]
- Plan: [[../archive/plans/PLAN-76-android-rules|PLAN-76]]
- Prototype: `design/prototypes/android/04-rules.html`, `05-rule-form.html`

## Acceptance

- [ ] Tabs Personnelles / Liste partagée; all personal rules listed, sorted by expiry; count equals rows
- [ ] Row menu: Prolonger, Rendre permanente, Supprimer with undo snackbar; whole row toggles
- [ ] Full-screen form from an extended FAB, plain wording, phone keyboard, prefill accepted
- [ ] `cd android && ./gradlew :matcher:test :app:assembleDebug`
