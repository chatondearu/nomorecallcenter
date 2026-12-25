---
title: "feat(account): delete an account and its data from the app and the web"
status: in-progress
priority: P1
updated: 2026-12-25
github_issue: 145
---

## Goal

A user can download their data and get their account deleted, from `/compte` on their server,
opened by the Android app.

- PRD: [[../prd/PRD-143-google-play-release|PRD-143]]
- Plan: [[../plans/PLAN-143-google-play-release]] § Slice 2

## Acceptance

- [ ] `/compte`: JSON export (profile, rules, call history: prefix, time, action) and deletion
      with password
- [ ] Mode setting: `request` (default, admin processes it, pending state) or `immediate`
- [ ] `/delete-user` refused in `request` mode and without password
- [ ] The admin cannot delete itself; instance erasure is documented
- [ ] Android settings entry opens `/compte`; app signs out once the account is gone
- [ ] Public page `/account-deletion` naming the app and Neo Matix Limited, with retained data
- [ ] Acceptance check for both modes and the cascade
