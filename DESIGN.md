# DESIGN.md — nomorecallcenter

Agent-readable design system. **Source of truth for UI work.**  
Stitch export under `design/stitch-reference/` is **inspiration only** — do not copy HTML page-by-page (components drift between screens).

## Product & brand

- **Name**: nomorecallcenter  
- **Essence**: calm, utilitarian, privacy-first — « Un téléphone silencieux, un contrôle limpide »  
- **Language**: French (FR-first)  
- **Visual system**: Material Design 3 (tonal surfaces, role colors, no neon / no purple-gradient SaaS cliché)

### Correct product framing (do not copy Stitch myths)

Stitch mocks sometimes invent offline-only / P2P / SIP / “cluster” stories. **Ignore those.** Canonical product (ADR-001…008):

- Android Call Screening + **self-hosted multi-user** server (invite-only, Better Auth)
- Shared lists moderated; personal TTL rules synced
- Privacy: members see **prefix / hash**. The phone journal shows the caller number. An instance admin can reveal one clear number (ADR-010).
- Default block: **silent reject**

## Surfaces

| Surface | Stack | Notes |
| ------- | ----- | ----- |
| Android app | Compose Material 3 | Bottom nav: Accueil · Règles · Stats · Paramètres |
| Public site | Nuxt + shared layer | Landing + docs links; F-Droid / self-host CTAs |
| Admin | Nuxt admin + shared layer | Sidebar; proposals; invites; live event feed |

Same **MD3 role names** and hex values on all three (Android via generated `ColorScheme`).

## Seed & colors

- **Seed**: `#1A6352` (Deep Forest Pine)  
- **Scheme**: MD3 tonal spot, light and dark, generated with `@material/material-color-utilities`  
- **Canonical palette** (ADR-009, amendment 2026-12-21): the generated tonal-spot roles, light and dark. Light `primary` is `#0f6b57`. The Stitch snapshot is retired.
- **Source**: `design/tokens/source.json` is the only hand-edited file (seed, status source colours, accent, radii, spacing).
- **Generator**: `pnpm tokens:generate` (`design/tokens/generate.mjs`, Node ≥ 22.15) writes `design/tokens/md3-colors.json` (web preset), Android `ui/theme/Color.kt` and `design/prototypes/assets/tokens.css`. Never edit these three by hand: `pnpm tokens:check` fails on a stale file and runs with the `@nmcc/shared` tests.
- **Dark theme**: follows the OS on both platforms (`prefers-color-scheme` on web, `isSystemInDarkTheme()` on Android). No manual switch in the product.
- **Fixed brand colours** (`pine`, `tilleul`, `paper`): logo and launcher icon only; they do not follow the theme. Web `brand-*` classes, Android `LocalNmccExtendedColors`.

### Semantic extras (not raw hex in components)

| Role | Meaning |
| ---- | ------- |
| primary | Protection active, primary CTAs (filled). `primary-container` is the light tonal container, not a dark block |
| secondary | Framing, secondary chips |
| tertiary | Technical metadata, sync/instance hints |
| error | Destructive / blocked emphasis (use sparingly) |
| status-blocked | Muted rose for “rejeté” |
| status-allowed | Tempered jade for “légitime” |
| status-watch | Ochre for heuristic / pending |
| accent | Brand “tilleul” yellow-green. Decoration only, never a status |

Each status and the accent is an MD3 custom colour with four roles (`status-blocked`, `on-status-blocked`, `status-blocked-container`, `on-status-blocked-container`), light and dark. Web: `system-*` classes (`bg-system-status-blocked-container`); `text-status-blocked` stays as a short alias. Android: `LocalNmccExtendedColors.current`.

Never hardcode random hex in Vue/Kotlin UI — only MD3 / semantic tokens.

## Brand

Decision: ADR-012. Sheet: `design/prototypes/brand/brand.html`. The SVG sources stay in `design/prototypes/brand/`; product files are derived from them and say so in a header comment.

| Piece | Android (`ui/brand/`, `res/`) | Web (`@nmcc/shared`) |
| ----- | ----------------------------- | -------------------- |
| Logo (mark + name) | `BrandLogo` | `BrandLogo` (`auto` follows the theme, `light`, `dark`, `mono`) |
| Mark on its pine tile | `BrandMark`, launcher `@mipmap/ic_launcher` | `BrandMark`, `favicon.svg` |
| Mark, one colour | `BrandGlyph`, notification `ic_stat_nmcc` | `BrandMark` with `mono` |
| Icons (23, stroke) | `NmccIcons.Home` … | `NmccIcon` with `name`; `NmccIconSprite` mounted once in the app root |
| Protection light | `ProtectionLight(lit)` | `ProtectionLight` with `lit` |
| Illustrations (4) | `Illustration(NmccIllustration.Calm)` … | `NmccIllustration` with `name` |

- **Mark**: a lowercase "n" and its dot on a pine tile. At 24 px and below, the small drawing (both components switch on their own).
- **Name**: `nomorecallcenter`, one lowercase word, everywhere, the launcher label included. "nomore" heavy, "callcenter" light.
- **Clear space**: a quarter of the tile height on the four sides.
- **Minimum sizes**: full logo 20 px high; below, the mark alone. In a narrow layout the mark alone is enough when the name is written elsewhere on the screen.
- **Accent**: tilleul marks one point per screen (the light, the dot of the logo, the touch of an illustration). Never a status, never text on a light background; text on a tilleul fill is `on-accent-container`.
- **Protection light**: a full dot when the protection is active, a ring when it is not; the word always goes with it. It settles once (320 ms, `cubic-bezier(0.2, 0, 0, 1)`) when it appears or changes state, and is immediate with reduced motion. Nothing loops.
- **Icons**: 24 grid, 20 live area, 2 px stroke, round caps and joins, a filled dot as the only solid shape. Next to a visible label an icon is decorative (web: no `label` prop; Android: `contentDescription = null`). A Material Symbols outlined glyph only when the set lacks one, redrawn to the rule before the next release.
- **Illustrations**: a `secondary-container` arch, a ground line, flat `primary` and `primary-container` objects, exactly one tilleul dot. What comes from outside is `outline` grey and stays out of the arch. No character, no face, no padlock, no threatening shield. Always decorative.

Do not: stretch the mark, change the tile colour, remove the dot, draw the mark in tilleul on a light background, frame an interactive component with the arch.

### Voice

- **Calm**: state, do not alarm. No exclamation mark, no « menace », no « danger ».
- **Clear**: one sentence, one fact. The subject is the call or the phone, not the app.
- **Frank**: say what leaves the phone and what an administrator can see.
- **Discreet**: a touch of wit in an empty state, never in an error. Use « vous ».

| Where | Write | Not |
| ----- | ----- | --- |
| Notification | « Appel bloqué · +33 1 99 00 01 42 · Liste ARCEP » | « Spam neutralisé ! » |
| Empty journal | « Aucun appel filtré pour l'instant. Les appels bloqués et autorisés apparaîtront ici. » | « Oups, c'est bien vide par ici… » |
| Connection error | « L'instance ne répond pas. Vérifiez l'adresse, puis réessayez. » | « Erreur réseau : ECONNREFUSED. » |

Signature, with the logo only: « Le numéro reste dehors. »

## Typography

| Surface | Family |
| ------- | ------ |
| Android | **Roboto** / Compose Material3 defaults |
| Web (site + admin) | **Roboto Flex** (or Roboto) — **not Inter** (Stitch default discarded) |

Use MD3 type roles: `display` · `headline` · `title` · `body` · `label` (see Stitch scale in `design/stitch-reference/` for sizes; remap family only).

Phone numbers / prefixes / hashes: tabular nums (`tnum`) where available.

## Layout & shape

- 8dp grid (4dp half-step)  
- Radii: 4 / 8 / 12 / 16 / full (chips, FABs, nav pills)  
- Elevation: **tonal surfaces**, not heavy shadows  
- Touch targets ≥ 48dp on mobile  

## Components (Reka first on web)

Build in Nuxt **shared layer** with **UnoCSS** shortcuts/aliases + **Reka UI** primitives. Custom components only if Reka cannot cover the pattern.

Priority patterns:

1. Status / shield card (protection on/off)  
2. Stat tiles (counts)  
3. Activity / event rows (prefix or hash, action, time)  
4. TTL chips (`1h` `24h` `7j` `30j` `Permanent`)  
5. FAB / primary filled button  
6. Bottom nav (app) / sidebar (admin)  
7. Proposal queue row (approve / reject)  
8. Outlined fields (instance URL, prefix input)

Histoire documents these in the shared package (isolated from consumer `nuxt.config`).

## Styling rules (agents)

1. **UnoCSS only** for styling on web — no new scattered `.css` files (exception: Histoire setup / reset, documented).  
2. Prefer **theme aliases** and shortcuts (`bg-primary`, `text-on-surface`, `rounded-md`, …).  
3. **Reka UI** before custom widgets.  
4. **MD3 roles only** — no one-off brand hex in templates.  
5. Copy in **French**; keep terminology aligned with PRD (proposition, liste globale, rejet silencieux).  
6. Do **not** resurrect Stitch copy about “100% hors ligne”, SQLite-as-product, federation, or open signup.

## Reference screens (structure, not pixel-perfect)

Under `design/stitch-reference/`:

| Folder | Use for |
| ------ | ------- |
| `…_accueil_statut` | App home / protection card / bottom nav |
| `…_r_gles_de_blocage` | Rules list |
| `…_ajouter_une_r_gle` | Add rule + TTL |
| `…_statistiques_historique` | Stats |
| `…_site_public_documentation` | Marketing IA (hero, 3 steps, self-host) |
| `…_admin_vue_d_ensemble_*` | Admin overview density |
| `…_admin_file_de_mod_*` | Proposals queue |

Missing vs PRD (still to design in-product): onboarding Call Screening role, settings/instance URL, invites UI, admin live feed page.

## UI pass (prepared, not built)

Stitch HTML stays reference. Reka UI and Histoire are named in ADR-009 and are **not installed**. First visual pass uses the shared Uno preset (now loaded by admin and the public app) and native controls. Add Reka only when a dialog, menu, or tabs primitive is actually needed.

Build these in the shared layer before restyling pages:

1. Protection card (role held / not held)
2. Stat tile
3. Event row (hash for server surfaces, caller number only on the device journal)
4. Chips: TTL `1h` `24h` `7j` `30j` `Permanent`, effect `Bloquer` / `Autoriser`
5. Filled button and outlined field
6. App bottom nav and admin sidebar (same tokens, different shell)

Then apply, in this order:

| Surface | Now | Target structure |
| ------- | --- | ---------------- |
| Admin | Sidebar + raw lists, tokens working after the Uno fix | Overview density from Stitch, proposal queue with Approuver / Rejeter, invite form, feed row with hash and an explicit Révéler for admins |
| Public site | One unstyled API sentence in `@nmcc/app` | Landing: hero, 3 steps, self-host + F-Droid. No SQLite, federation, or open signup |
| Android | Compose screens, much of the copy still English | French. Home protection card, rules with allow/block + TTL, stats, settings (instance URL, contacts-only, hidden numbers, notification off by default) |

Do not copy Stitch Inter, page-specific nav, or portrait images.

## Related

- ADR-009 (design system)  
- ADR-012 (brand identity and icon set)  
- PRD-1 · PLAN-1  
- Explore ticket: Design system MD3 web + Android alignment  
