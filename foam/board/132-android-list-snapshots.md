---
title: "fix(android): bundled list and server list share one revision counter"
status: done
priority: P1
updated: 2026-12-23
github_issue: 132
---

## Goal

The phone keeps the bundled and server lists as two snapshots, so neither erases or hides the other.

- PRD: [[../prd/PRD-132-block-lists|PRD-132]]
- Plan: [[../archive/plans/PLAN-132-android-list-snapshots]]

## Acceptance

- [x] A test reproduces the two collision cases and fails before the fix
- [x] The server snapshot has its own revision; the first sync uses `since=0`
- [x] App start and bundle upgrades never remove server entries
- [x] An upgraded phone keeps blocking offline and fully resyncs at its next sync
- [x] Changing the instance URL drops the previous snapshot
