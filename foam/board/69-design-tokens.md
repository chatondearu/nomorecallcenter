---
title: "feat(ui): generate the MD3 tokens once for web and Android"
status: in-progress
priority: P0
updated: 2026-12-22
github_issue: 69
---

## Goal

One generator writes the MD3 roles (light, dark, status, accent, brand) for the web preset and for Android; the unreadable web primary button (ADM-01) is fixed first.

Closes: ADM-01, X-02, X-05 (token part). Epic #68.

- PRD: [[../prd/PRD-69-design-tokens-and-web-kit|PRD-69]]
- Plan: [[../plans/PLAN-69-design-tokens|PLAN-69]]
- Prototype: `design/prototypes/index.html` (Tokens), `design/prototypes/assets/tokens.css`

## Acceptance

- [ ] `FilledButton` is `on-primary` on `primary`; a kit test asserts role pairs by contrast
- [ ] One command regenerates `design/tokens/md3-colors.json` and Android `Color.kt`; a check fails on stale output
- [ ] Web and Android light `primary` are `#0f6b57`; dark scheme applies on both
- [ ] `pnpm test`, `pnpm typecheck`, `pnpm build`, `cd android && ./gradlew :matcher:test :app:assembleDebug`
