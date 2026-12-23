---
title: "feat(android): first run, home, journal and settings"
status: done
priority: P1
updated: 2026-12-23
github_issue: 75
blocked_by: [69, 71, 84]
---

## Goal

First Android slice: first run for the call-filtering role, home as a status screen, a journal with actions per call, settings in four sections hosting the test tool and the SMS switch.

Closes: AND-01, 02, 04, 06, 11 (settings), 13, 14, 15, 16, 17 (tap), 18, 19, 21 (home, journal), 24, 25. Epic #68.

Blocked by: #69, #71, #84 (the issue body still lists #69 and #71 only; #84 was added by the maintainer's parity decision of 2026-12-22)

- PRD: [[../prd/PRD-75-android-screens|PRD-75]]
- Plan: [[../archive/plans/PLAN-75-android-home-journal-settings|PLAN-75]]
- Prototype: `design/prototypes/android/01-onboarding.html`, `02-home.html`, `03-journal.html`, `07-settings.html`, `09-system.html`

## Acceptance

- [ ] First run asks for the role once; home is the protection card, the last three calls and "Tout l'historique"
- [ ] Journal grouped by day; entry sheet allows, blocks for good, copies, links to the matched rule
- [ ] "Tester un numéro" lives in settings and writes nothing
- [ ] Settings in four sections with whole-row switches; À propos; notification tap opens the call
- [ ] `cd android && ./gradlew :matcher:test :app:assembleDebug`
- [ ] `pnpm ui:parity` passes with the screens of this slice registered
- [ ] CI captures the registered Android screens (PLAN-75 task "CI captures", from the PR #93 review)
- [ ] Selected TTL chip uses `secondaryContainer` (PLAN-75 task "`TtlChipRow` selected chip", from the PR #93 review)
