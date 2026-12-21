# Design audit — "before" captures

The current UI as it renders, taken on 2026-12-21 for the design audit
([`foam/design-audit/REPORT.md`](../../foam/design-audit/REPORT.md), phase 2 step 0).
Phase 1 had no rendered evidence; this is the set its findings are checked against,
and the reference the prototypes under [`design/prototypes/`](../prototypes/index.html) are compared to.

## What is here

| Path | Content |
| ---- | ------- |
| `before/web/site-*` | Public site `/` at 375 / 768 / 1440 |
| `before/web/admin-*` | Admin `/login`, `/`, `/proposals`, `/invites`, `/events` at 375 / 768 / 1440 |
| `before/web/admin-login-error-*` | Wrong password: the server message shows in English (X-04) |
| `before/web/admin-invites-created-*` | Created state: token only, no link, no copy (X-01, ADM-04) |
| `before/web/admin-events-revealed-*` | One number revealed after the native confirm (ADM-06) |
| `before/web/admin-home-menu-open-w375.png` | Mobile menu open (ADM-13) |
| `before/web/measured.json` | Contrast of the rendered colours for ADM-01 and ADM-05 |
| `seed-before.mjs`, `capture-before.mjs` | How the set was produced |

Full-page PNGs, light theme (the UI has no dark theme, X-05), French locale of the dev machine.

## Reproduce

```bash
pnpm install
pnpm dev:design                        # Postgres + API :3000 + admin :3001
node design/audit/seed-before.mjs      # admin, one member, 11 events, 3 proposals
node design/audit/capture-before.mjs   # writes before/web/
```

Use a throwaway database: the seed creates accounts and the capture creates two invitations (their tokens are visible in `admin-invites-created-*`) and reveals a number.
Seeded phone numbers come from the ARCEP ranges reserved for fiction.

## Limits

- **Android is not captured.** `pnpm android:design:capture` found no device and no emulator was running on the capture machine. Run `pnpm android:emulator:daemon` then `pnpm android:design:capture` (see [`design/android-emulator.md`](../android-emulator.md)) and copy `design/shots-android/*.png` to `before/android/`.
- The Nuxt DevTools badge (bottom centre) is part of the dev build, not of the product.
- Admin timestamps move with each run; the seed spreads events over the last two days.
- `pnpm dev:design` never reports "ready": its health probe greps `"ok":true`, and the Nuxt dev server pretty-prints JSON (`"ok": true`). The servers do start, then the script stops them after its 180 s timeout. For this set the two dev servers were started with `pnpm dev:api` and `pnpm dev:admin`. The script is outside the scope of step 0 and is left as is.

## Measured contrast (rendered, WCAG 2.x)

| Finding | Pair | Report | Measured |
| ------- | ---- | ------ | -------- |
| ADM-01 | `FilledButton` label on its container ("Se connecter", "Copier") | about 1.3:1 | **1.29:1** (`#ffffff` on `#a2f2d9`) |
| ADM-05 | `OutlinedField` border on the page surface | about 1.6:1 | **1.62:1** (`#bfc9c4` on `#f5fbf7`) |
| ADM-05 | `OutlinedField` border on its own fill | not given | **1.54:1** (`#bfc9c4` on `#eff5f1`) |
| ADM-05 | `OutlinedField` fill on the page surface | "one step" | **1.05:1** |

ADM-01 is confirmed as a Blocker on the capture: see any `admin-*` file with a primary button.
