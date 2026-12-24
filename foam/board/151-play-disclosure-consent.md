---
title: "feat(android): disclosure and consent before anything is sent to an instance"
status: in-progress
priority: P1
updated: 2026-12-24
github_issue: 151
---

## Goal

The user reads what the app sends, and agrees, before anything is collected.

- PRD: [[../prd/PRD-143-google-play-release|PRD-143]]
- Plan: [[../plans/PLAN-143-google-play-release]] § Slice 2b

## Acceptance

- [x] Disclosure with accept and refuse before the first sign-in and before the contacts prompt
- [x] No event queued or sent without consent, including after an upgrade from 0.4.0
- [x] Consent is tied to the server URL: another server asks again
- [x] Parity registration and a test
