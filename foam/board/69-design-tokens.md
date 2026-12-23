---
title: "feat(ui): generate the MD3 tokens once for web and Android"
status: done
priority: P0
updated: 2026-12-23
github_issue: 69
---

## Goal

One generator writes the MD3 roles (light, dark, status, accent, brand) for the web preset and for Android; the unreadable web primary button (ADM-01) is fixed first.

Closes: ADM-01, X-02, X-05 (token part). Epic #68.

- PRD: [[../prd/PRD-69-design-tokens-and-web-kit|PRD-69]]
- Plan: [[../archive/plans/PLAN-69-design-tokens|PLAN-69]]
- Prototype: `design/prototypes/index.html` (Tokens), `design/prototypes/assets/tokens.css`

## Acceptance

- [x] `FilledButton` is `on-primary` on `primary`; a kit test asserts role pairs by contrast
- [x] One command regenerates `design/tokens/md3-colors.json` and Android `Color.kt`; a check fails on stale output
- [x] Web and Android light `primary` are `#0f6b57`; dark scheme applies on both
- [x] `pnpm test`, `pnpm typecheck`, `pnpm build`, `cd android && ./gradlew :matcher:test :app:assembleDebug`
