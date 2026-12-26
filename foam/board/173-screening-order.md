---
title: "feat(android): contacts ring by default, new screening order"
status: in-progress
priority: P1
updated: 2026-12-26
github_issue: 173
---

## Goal

A contact rings in both modes, unless personally blocked.

- PRD: [[../prd/PRD-172-allow-and-contacts-modes|PRD-172]]
- Plan: [[../plans/PLAN-172-allow-and-contacts-modes]] § Slice 1

## Acceptance

- [ ] A contact in a listed range rings in both modes; a personal block on it blocks; a user allow beats everything
- [ ] Number test and journal source follow the same order
- [ ] Contacts disclosure and privacy texts updated
- [ ] Matcher tests cover every row of the PRD table
