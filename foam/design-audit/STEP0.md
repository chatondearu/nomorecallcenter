# Design audit — phase 2, step 0 (tokens, kit CSS, "before" captures)

- **Status**: done, PR open — [#61](https://github.com/chatondearu/nomorecallcenter/pull/61)
- **Date**: 2026-12-21
- **Tags**: #design #ux #audit
- **Follows**: [`REPORT.md`](REPORT.md) part 4, step 0
- **Maintainer decisions applied**: 1 generated tonal-spot palette · 2 invitation redeemed on a web page (`site/02-join`) · 3 "propose to shared list" as journal-entry and rule-row action, block rules only · 4 web density profile and Reka UI · 5 admin reveal recorded and shown as such

## Progress

| Step | State |
| ---- | ----- |
| Generate light + dark roles from seed `#1A6352`, status roles | done — `design/prototypes/generate-tokens.mjs` |
| `design/prototypes/assets/tokens.css` (roles, status, type, shape, spacing, expressions) | done, generated |
| Re-check every contrast figure of the report | done — two hex / tone figures corrected, all ratios confirmed |
| `design/prototypes/assets/kit.css` (part 3.4 point 5 list) | done |
| `design/prototypes/index.html` (hub, theme toggle, 17 planned pages, kit specimens) | done, checked at 375 and 1440, light and dark, no horizontal overflow |
| "Before" captures, web | done — 26 PNG + `measured.json` in `design/audit/before/web/` |
| "Before" captures, Android | **not captured** — no device, no emulator running |
| ADR note for decision 5 | done — [[../decisions/ADR-011-admin-reveal-is-recorded\|ADR-011]] |
| Record decision 1 | done — ADR-009 amendment, `DESIGN.md` § Seed & colors |

## Deliverables

| Path | What |
| ---- | ---- |
| `design/prototypes/generate-tokens.mjs` | Generator: writes `tokens.css`, prints the tables below. Uses the `@material/material-color-utilities` of `@nmcc/shared`, so it produces the same roles as the web preset |
| `design/prototypes/assets/tokens.css` | `--um3-*` colour roles (same names as the web preset), 12 status roles, MD3 type roles as font shorthands, radii, spacing, and three expressions: default (admin), `.site`, `.android` |
| `design/prototypes/assets/kit.css` | Web: Button (filled / tonal / outlined / text / danger, busy, disabled), Field (supporting, error), CopyField, StatusPill, StatTile, EventRow, ProtectionCard (active / inactive / mode), Dialog, Toast with undo, Tabs, DataTable, EmptyState, PageHeader, NavItem + admin shell. Android: ProtectionCard, JournalRow and RuleRow (`.list-item`, whole-row switch, menu), action sheet, SettingsSection, EmptyState, device frame 412 × 915, app bar, navigation bar, extended FAB, snackbar. Also needed by the planned pages: Chip, Segmented, Switch, Banner, Bar, Skeleton, Menu |
| `design/prototypes/index.html` | Hub: links to the 17 planned pages (marked "À venir"), direction summary, the five decisions, glossary, token swatches with live contrast, markup specimen for every kit class, page conventions |
| `design/audit/` | "Before" set and the two scripts that produced it — see [`design/audit/README.md`](../../design/audit/README.md) |

## Contrast figures re-checked

Generated with material-color-utilities 0.4.0, `SchemeTonalSpot`, contrast level 0. Ratios are WCAG 2.x. "Measured" means read with `getComputedStyle` on the running dev UI (`design/audit/before/web/measured.json`).

| Finding | Pair | Report | Computed | Measured | Verdict |
| ------- | ---- | ------ | -------- | -------- | ------- |
| ADM-01 current | web `on-primary` on `primary-container` | about 1.3 | 1.29 | 1.29 | confirmed, Blocker stands |
| ADM-01 proposed | web `on-primary` on `primary` | about 6.5 | 6.44 | — | confirmed |
| ADM-05 current | web `outline-variant` on `surface` | about 1.6 | 1.62 | 1.62 | confirmed |
| ADM-05 proposed | web `outline` on `surface` | about 4.3 | 4.29 | — | confirmed |
| 3.1 role pairs | snapshot `onPrimaryContainer` on `primaryContainer` | ≈ 4.5 | 4.53 | — | confirmed |
| 3.1 role pairs | snapshot `onSecondaryContainer` on `secondaryContainer` | ≈ 4.6 | 4.58 | — | confirmed |
| X-02, 3.3 | web `primary` | tone 40 ≈ `#226958` | tone 40, **`#0f6b57`** | `#0f6b57` | **hex wrong** |
| 3.1 emphasis | snapshot `primaryContainer` tone | ≈ 38 | **37.4** | — | off by one after rounding |
| 3.1 emphasis | snapshot `primary` tone | ≈ 27 | 27.4 | — | confirmed |
| ADM-01, ADM-05 | tones of `primary-container`, `on-primary`, `outline-variant`, `surface` | 90, 100, 80, 98 | 89.9, 100, 80.1, 98.1 | — | confirmed |

### Figures of the report that were wrong

1. **Web `primary` is `#0f6b57`, not `#226958`** (X-02 "Current", table 3.3). The tone is 40 as stated; the hex quoted is the Stitch snapshot's `surfaceTint`, which has lower chroma than the generated tone-40 colour. No ratio in the report depended on it.
2. **Snapshot `primaryContainer` is tone 37.4**, reported "≈ tone 38" (3.1 Emphasis levels). Does not change the finding.

### Figures the report did not give

- `OutlinedField` border on its own fill: 1.54:1; the fill against the page: 1.05:1 (ADM-05 is slightly worse than reported, since the fill does not separate the field either).
- Report 3.4 point 1 says Android's colours "shift slightly lighter". The shift is 13 tones: filled buttons and the active protection card go from white on `#004a3c` (10.27:1) to white on `#0f6b57` (6.44:1). Still above AA; the deep pine becomes a mid pine. Worth a look on the first Android prototype.

### Role pairs the kit relies on

| Text | On | Light | Dark |
| ---- | -- | ----- | ---- |
| on-primary | primary | 6.44 | 7.73 |
| on-primary-container | primary-container | 7.21 | 7.21 |
| on-secondary-container | secondary-container | 7.20 | 7.20 |
| on-tertiary-container | tertiary-container | 7.27 | 7.27 |
| on-error | error | 6.46 | 7.72 |
| on-error-container | error-container | 7.24 | 7.24 |
| on-surface | surface | 16.31 | 14.33 |
| on-surface-variant | surface | 8.90 | 10.88 |
| on-surface-variant | surface-container-highest | 7.23 | 7.26 |
| primary | surface | 6.14 | 10.89 |
| primary | surface-container-highest | 4.99 | 7.27 |
| error | surface | 6.16 | 10.88 |
| inverse-on-surface | inverse-surface | 11.56 | 10.17 |
| inverse-primary | inverse-surface | 7.73 | 4.99 |
| on-status-blocked / allowed / watch | its colour | 6.43–6.46 | 7.72–7.73 |
| on-status-…-container | its container | 13.24–13.33 | 7.25–7.27 |
| status-blocked / allowed / watch (as text) | surface | 6.14–6.16 | 10.86–10.89 |
| outline (border) | surface | 4.29 | 5.83 |
| outline (border) | surface-container-lowest (field fill) | 4.50 | 6.10 |
| outline (border) | surface-container-highest | 3.49 | 3.89 |
| outline-variant (divider) | surface | 1.62 | 1.98 |

Every text pair passes AA (4.5:1) in both themes. `outline` passes the 3:1 non-text threshold as a border and is not used for text. `outline-variant` is decorative only (dividers, card edges): never the only boundary of a control.

Generated status roles (MD3 custom colours harmonised against the seed): blocked `#9b4429`, allowed `#006c51`, watch `#785a00` in light; they replace the three lone hexes of `md3-colors.json` in the prototypes.

## What could not be captured

- **Android, all five routes.** `pnpm android:design:capture` reported no device. Starting the AVD needs `nix develop`, a system image download and a window; the spec asked for Android only if an emulator was available. The Android findings stay source-based until someone runs `pnpm android:emulator:daemon` then `pnpm android:design:capture`.
- Web states not in the set: admin overview on a failed poll (ADM-10), proposal row while busy, empty lists (the database was seeded), `/login?error=admin`.
- Dark theme: the product has none (X-05), so there is nothing to capture.

## Notes for the next steps

- `pnpm dev:design` never reaches "ready": its health probe greps `"ok":true`, the Nuxt dev server answers pretty-printed JSON (`"ok": true`), and the script stops both servers after 180 s. Captures were taken with `pnpm dev:api` and `pnpm dev:admin` instead. One-line fix (`grep -Eq '"ok": ?true'`, twice in `scripts/dev-design.sh`), outside the scope of this step.
- Fonts: the prototypes load no remote font (report 3.1, privacy note). They use Roboto Flex and Roboto Mono when installed, the system font otherwise. Self-hosted font files are a product task.
- material-color-utilities 0.4.0 has extensionless ESM imports; the generator registers a small resolve hook so plain `node` can load it.
- `design/tokens/md3-colors.json` and Android `Color.kt` still hold the retired snapshot. Replacing them is ADR-009 decision 4 (product code, through intake).
- Page workers: start from the "Conventions" section of the hub and copy markup from its "Kit" section.

## Worker log

Commands denied to the worker during this step, and what was done instead:

| Command | Kind | Instead |
| ------- | ---- | ------ |
| `which node pnpm mise docker adb emulator` (chained with others) | read | toolchain checked by running the plain commands instead |
| `adb devices` | read | emulator availability taken from the output of `pnpm android:design:capture` |
| `curl` on `127.0.0.1:3000` and `:3001` (twice) | read | health read from `seed-before.mjs` instead |
| `cp -r design/shots design/audit/before` | write | `capture-before.mjs` writes into `design/audit/before/web/` directly; `design/shots/` (git-ignored) still holds the first run |
| `docker compose stop postgres` | write | **the Postgres container `proto-step0_postgres_1` started by `pnpm dev:design` is still running on port 5432**, with its volume |
