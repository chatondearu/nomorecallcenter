# PLAN-70 — Web kit on Reka UI

- **Status**: verify
- **PRD**: [[../../prd/PRD-69-design-tokens-and-web-kit|PRD-69]]
- **GitHub**: [#70](https://github.com/chatondearu/nomorecallcenter/issues/70)
- **Date**: 2026-12-22

## Summary

Build the web kit of the validated direction in `@nmcc/shared`: sixteen components (the fourteen of the issue body plus Banner and Chip, added on 2026-12-22 for the parity contract of #84), three of them on Reka UI primitives, with the web density profile, MD3 type roles as Uno shortcuts and self-hosted fonts. Pages keep compiling; their redesign is in other issues.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../../decisions/ADR-009-design-system\|ADR-009]] | Shared Nuxt layer, UnoCSS only, Reka UI first, Roboto Flex, no raw hex, no extra CSS file without justification |
| [[../../decisions/ADR-010-caller-number-storage\|ADR-010]] | `EventRow` shows a prefix or a hash; it never decides what the server exposes |

Do not violate accepted ADRs without superseding them.

## Scope

### In scope

- `modules/shared/app/components/**`, `modules/shared/uno.config.ts`, `modules/shared/unocss/preset.ts` (shortcuts, density variables), `modules/shared/nuxt.config.ts`, `modules/shared/package.json`, `pnpm-workspace.yaml` (catalog), font files under `modules/shared/`
- Call sites of renamed components in `modules/admin/app/**` and `modules/app/app/app.vue` (rename only)
- `DESIGN.md` §§ Typography, Layout & shape, Components, Glossary; ADR-009 amendment (web density profile); `NOTICE` (font licence)

### Out of scope

- Page redesign (PRD-73, PRD-79), icons and logo (#71), Histoire, Android

## Technical approach

Reference for every size, state and class: `design/prototypes/assets/kit.css` and the hub's "Kit › Expression web" specimens. Translate to Uno shortcuts and component templates; do not copy the CSS file.

1. **Foundations** (preset): density variables as theme values (`control-h` 40, `control-radius` 8, `card-radius` 12, `target-min` 44); a `.site` expression that switches body to 16/24; type-role shortcuts `text-display-lg … text-label-sm` from the `--type-*` table of `tokens.css`; `num` shortcut for tabular figures; state-layer shortcuts for hover (8 %) and pressed (12 %).
2. **Fonts** (built differently, see Implementation notes): Roboto Flex and Roboto Mono variable files (SIL OFL) under the shared layer's public assets, `@font-face` through Uno preflight or the existing `main.css`; remove `presetWebFonts({ provider: 'google' })` (`uno.config.ts:13-19`) and the `preconnect` links (`nuxt.config.ts:34-37`); `theme-color` from a role.
3. **Reka UI**: add `reka-ui` to the catalog and to `@nmcc/shared`. Dialog on `DialogRoot` family, Toast on `ToastProvider` family (one provider composable, `useToast().show({ text, undo })`), Tabs on `TabsRoot` family. Everything else is plain markup.
4. **Components**: Button (variant prop, `busy`, renders `<a>` when `to` / `href` is given), Field (label, `supportingText`, `error`, ids for `aria-describedby`, trailing slot for the password toggle), CopyField (read-only value, button, status line with `role="status"`, manual fallback text), StatusPill, StatTile, EventRow, ProtectionCard (active / inactive / mode), DataTable (stacks below `md` with `data-label`), EmptyState (slot for an illustration), PageHeader (title, description, action slot), NavItem, Banner (`watch`, `error`; text and an optional action slot; from `.banner` of `kit.css`), Chip (selected / unselected, `aria-pressed` or radio role as in the hub specimen; from `.chip`). Icons arrive through slots: the kit does not depend on #71.
5. **Migration**: `FilledButton` → Button, `OutlinedField` → Field at every call site; delete `TtlChips.vue` and `EffectChips.vue` (no page uses them, report part 1).
6. **Test**: extend the role-pair test of #69 to every new component; keep "no hex, no static palette class in `components/`".

## Tasks

- [x] Density, type-role and state-layer shortcuts in the preset
- [x] Self-hosted fonts; Google provider and preconnect removed
- [x] `reka-ui` installed; Dialog, Toast (with undo), Tabs
- [x] Button, Field, CopyField, StatusPill
- [x] StatTile, EventRow, ProtectionCard updated to the profile
- [x] DataTable, EmptyState, PageHeader, NavItem
- [x] Banner, Chip
- [x] Call sites renamed; `TtlChips`, `EffectChips` deleted
- [x] Kit tests (role pairs, a11y attributes of Field and Dialog)
- [x] `DESIGN.md`, ADR-009 amendment, `NOTICE`

## Implementation notes (2026-12-22)

- **Deviation, fonts** (the worker asked; the orchestrator chose this option on 2026-12-22): no font file is checked in. Roboto Flex and Roboto Mono come from the catalog packages `@fontsource-variable/roboto-flex` and `@fontsource-variable/roboto-mono` (both OFL-1.1), whose `wght.css` the shared `nuxt.config.ts` lists in `css`. Vite bundles the files into `_nuxt/`, so the instance serves them and no request goes to a font CDN. This removes the "font files add weight to the repo" risk; the cost is two more dependencies. A build emits twelve `woff2` files (latin, latin-ext, cyrillic, greek, vietnamese; about 240 kB in all). A French page downloads the two latin files, 34.7 kB and 32.8 kB. The packages name the families `Roboto Flex Variable` and `Roboto Mono Variable`: the font stacks start with those names.
- Density values are theme entries, not CSS variables: `min-h-control` (40 px), `max-md:min-h-target` (44 px), `rounded-control` (8 px), `rounded-card` (12 px). The 12 px half-step is `px-3` / `gap-3`.
- `site` is a shortcut (`text-body-lg`) set on the root element of the public app; `body` is 14 / 20 in `main.css`, which also holds the global focus outline and the reduced-motion rule (existing file, no new CSS file).
- The role variables are hex values, so `bg-system-scrim/32` has no effect. Partial opacity goes through `color-mix` shortcuts: `bg-scrim`, `bg-disabled`, `border-disabled`, `text-disabled`, `bg-row-hover`.
- `Button` has a sixth variant, `danger-text` ("Retirer" in the hub), and `size="sm"` (36 px). A `danger` outlined variant is not built: no hub specimen uses it.
- `Chip` only draws the chip and sets `aria-pressed`, or `role="radio"` with `aria-checked`. Arrow keys and `tabindex` belong to the radiogroup that a page builds around it.
- `Toast` is one component to mount in a layout; `useToast()` holds the queue. No layout mounts it yet: pages adopt Dialog and Toast in their own issues.
- `EventRow` keeps its props (`title`, `reason`, `status`, `time`) so call sites only changed where a component was renamed; it gains `tone` and an `#icon` slot. The inline phone and shield icons are gone (icons are #71).
- Component tests mount the kit with `@vue/test-utils` and `happy-dom` (dev dependencies of `@nmcc/shared`). Kit components import from `vue` and from each other explicitly so they mount without Nuxt.
- The role-pair test now requires an entry for every component file and refuses static palette classes (`text-primary`, `bg-error`) besides hex.
- Body text in the admin is now 14 / 20 where a page sets no size. Field borders moved from `outline-variant` to `outline` (ADM-05).

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| Renames ripple into pages other issues will rewrite | Rename only; no restyle. The page issues are blocked by this one, so there is no parallel edit |
| Font files add weight to the repo and the image | Variable fonts, latin subset, two files; state the size in the PR |
| Reka UI SSR hydration in the Nuxt layer | Render Dialog and Toast client-side where needed; check `pnpm build` and one page load of admin |

## Test plan

- [x] Vitest: Button renders each variant with its role pair; Field ties error and supporting text to the input; CopyField announces success and failure; Dialog confirm button text is the verb passed in
- [ ] Network panel on `/login` (admin) and `/` (app): not opened in a browser (no browser in the worker session). Checked instead: the built output of both apps contains no `fonts.googleapis.com` or `fonts.gstatic.com`, and the font files are emitted under `_nuxt/`
- [ ] `pnpm design:capture` on the existing routes: not run (outside the worker's allowed commands). `pnpm admin:acceptance` loads `/login` from the admin dev server and `pnpm build` compiles every page

## Verification

- [x] `pnpm install`, `pnpm test`, `pnpm typecheck`, `pnpm build`, `pnpm admin:acceptance` (also `pnpm db:generate`, `pnpm smoke`)
- [x] Update `DESIGN.md` and ADR-009 as listed
