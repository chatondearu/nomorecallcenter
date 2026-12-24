---
title: "feat(account): delete an account and its data from the app and the web"
status: backlog
priority: P1
updated: 2026-12-24
github_issue: 145
---

## Goal

A user can delete their account and its data, from the Android app and from the web.

- PRD: [[../prd/PRD-143-google-play-release|PRD-143]]
- Plan: [[../plans/PLAN-143-google-play-release]] § Slice 2

## Acceptance

- [ ] Password-checked deletion removes the account data listed in the plan
- [ ] The only admin cannot delete itself
- [ ] Android settings entry and web page `/compte`
- [ ] Acceptance check for the cascade
