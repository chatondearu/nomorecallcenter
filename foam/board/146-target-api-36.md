---
title: "build(android): target API 36"
status: in-progress
priority: P1
updated: 2026-12-24
github_issue: 146
---

## Goal

The app targets API 36.

- PRD: [[../prd/PRD-143-google-play-release|PRD-143]]
- Plan: [[../plans/PLAN-143-google-play-release]] § Slice 3

## Acceptance

- [ ] `compileSdk` and `targetSdk` 36; toolchain and CI follow
- [ ] Tests and parity pass; edge-to-edge and back checked on API 36
- [ ] Release APK passes the 16 KB zipalign check
