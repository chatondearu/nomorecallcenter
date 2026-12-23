---
title: "fix(site): invitation page follow-ups (acceptance env, heading focus, design routes)"
status: in-progress
priority: P2
updated: 2026-12-23
github_issue: 116
---

## Goal

Close the review follow-ups of PR #94 on the `/rejoindre` page and its scripts.

## Acceptance

- [ ] Command-line variables win over `.env` in `scripts/auth-acceptance.sh`
- [ ] Every `view` state of `/rejoindre` receives focus on its heading after a change
- [ ] Design captures include the `/rejoindre` form state with a valid invitation, with no secret or token committed
