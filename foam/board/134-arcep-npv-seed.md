---
title: "feat(lists): seed the ARCEP NPV prefixes and generate the Android bundle from one source"
status: in-progress
priority: P1
updated: 2026-12-24
github_issue: 134
blocked_by: [132, 133]
---

## Goal

Server seed and Android bundle come from one ARCEP source file.

Blocked by: #132, #133

- PRD: [[../prd/PRD-132-block-lists|PRD-132]]
- Plan: [[../plans/PLAN-134-arcep-npv-seed]]

## Acceptance

- [ ] One source file feeds seed and bundle; a stale bundle fails a test
- [ ] All NPV prefixes of the plan; the five overseas ones only after the caller spelling check
- [ ] `0892` labelled premium-rate
- [ ] ARCEP lists enabled by default
