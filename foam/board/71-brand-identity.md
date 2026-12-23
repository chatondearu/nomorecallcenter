---
title: "feat(brand): ship the logo, launcher and notification icons, and the icon set"
status: done
priority: P0
updated: 2026-12-23
github_issue: 71
blocked_by: [69]
---

## Goal

Export the validated identity into the product: adaptive launcher icon, notification icon and silent channel on Android, logo, 23-icon stroke set and illustrations on Android and web, ADR-012.

Closes: AND-17 (icon, silence), launcher taste note, report 3.3 "Icons". Epic #68.

Blocked by: #69

- PRD: [[../prd/PRD-71-brand-identity|PRD-71]]
- Plan: [[../archive/plans/PLAN-71-brand-identity|PLAN-71]]
- Prototype: `design/prototypes/brand/brand.html`, `design/prototypes/brand/README.md`, `design/prototypes/android/09-system.html`

## Acceptance

- [x] Adaptive icon with monochrome layer; manifest on `@mipmap/ic_launcher`; old vector deleted
- [x] Notification: `ic_stat_nmcc`, pine tint, `IMPORTANCE_LOW` on a new channel id
- [x] Icons, logo, protection light and illustrations available on Android and in `@nmcc/shared`; favicons
- [ ] ADR-012 written; launcher label not checked on a device (no emulator in the worker session): PRD-71 open question 1 stays open
- [x] `cd android && ./gradlew :matcher:test :app:assembleDebug`, `pnpm test`, `pnpm typecheck`, `pnpm build`
