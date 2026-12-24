---
title: "feat(android): Play build variant without SMS permissions"
status: in-progress
priority: P1
updated: 2026-12-24
github_issue: 147
---

## Goal

A `play` variant builds a signed AAB without SMS; the `github` APK keeps the SMS filter.

- PRD: [[../prd/PRD-143-google-play-release|PRD-143]]
- Plan: [[../plans/PLAN-143-google-play-release]] § Slice 4

## Acceptance

- [ ] `play` manifest and UI carry no SMS permission or wording
- [ ] `github` APK unchanged in behaviour, id and key
- [ ] Documented signed AAB command; CI and parity tasks updated
- [ ] ADR-015 amended for a separate upload key
