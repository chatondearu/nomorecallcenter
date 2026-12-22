# PLAN-70 — Web kit on Reka UI

- **Status**: draft
- **PRD**: [[../prd/PRD-69-design-tokens-and-web-kit|PRD-69]]
- **GitHub**: [#70](https://github.com/chatondearu/nomorecallcenter/issues/70)
- **Date**: 2026-12-22

## Summary

Build the web kit of the validated direction in `@nmcc/shared`: sixteen components (the fourteen of the issue body plus Banner and Chip, added on 2026-12-22 for the parity contract of #84), three of them on Reka UI primitives, with the web density profile, MD3 type roles as Uno shortcuts and self-hosted fonts. Pages keep compiling; their redesign is in other issues.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../decisions/ADR-009-design-system\|ADR-009]] | Shared Nuxt layer, UnoCSS only, Reka UI first, Roboto Flex, no raw hex, no extra CSS file without justification |
| [[../decisions/ADR-010-caller-number-storage\|ADR-010]] | `EventRow` shows a prefix or a hash; it never decides what the server exposes |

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
2. **Fonts**: Roboto Flex and Roboto Mono variable files (SIL OFL) under the shared layer's public assets, `@font-face` through Uno preflight or the existing `main.css`; remove `presetWebFonts({ provider: 'google' })` (`uno.config.ts:13-19`) and the `preconnect` links (`nuxt.config.ts:34-37`); `theme-color` from a role.
3. **Reka UI**: add `reka-ui` to the catalog and to `@nmcc/shared`. Dialog on `DialogRoot` family, Toast on `ToastProvider` family (one provider composable, `useToast().show({ text, undo })`), Tabs on `TabsRoot` family. Everything else is plain markup.
4. **Components**: Button (variant prop, `busy`, renders `<a>` when `to` / `href` is given), Field (label, `supportingText`, `error`, ids for `aria-describedby`, trailing slot for the password toggle), CopyField (read-only value, button, status line with `role="status"`, manual fallback text), StatusPill, StatTile, EventRow, ProtectionCard (active / inactive / mode), DataTable (stacks below `md` with `data-label`), EmptyState (slot for an illustration), PageHeader (title, description, action slot), NavItem, Banner (`watch`, `error`; text and an optional action slot; from `.banner` of `kit.css`), Chip (selected / unselected, `aria-pressed` or radio role as in the hub specimen; from `.chip`). Icons arrive through slots: the kit does not depend on #71.
5. **Migration**: `FilledButton` → Button, `OutlinedField` → Field at every call site; delete `TtlChips.vue` and `EffectChips.vue` (no page uses them, report part 1).
6. **Test**: extend the role-pair test of #69 to every new component; keep "no hex, no static palette class in `components/`".

## Tasks

- [ ] Density, type-role and state-layer shortcuts in the preset
- [ ] Self-hosted fonts; Google provider and preconnect removed
- [ ] `reka-ui` installed; Dialog, Toast (with undo), Tabs
- [ ] Button, Field, CopyField, StatusPill
- [ ] StatTile, EventRow, ProtectionCard updated to the profile
- [ ] DataTable, EmptyState, PageHeader, NavItem
- [ ] Banner, Chip
- [ ] Call sites renamed; `TtlChips`, `EffectChips` deleted
- [ ] Kit tests (role pairs, a11y attributes of Field and Dialog)
- [ ] `DESIGN.md`, ADR-009 amendment, `NOTICE`

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| Renames ripple into pages other issues will rewrite | Rename only; no restyle. The page issues are blocked by this one, so there is no parallel edit |
| Font files add weight to the repo and the image | Variable fonts, latin subset, two files; state the size in the PR |
| Reka UI SSR hydration in the Nuxt layer | Render Dialog and Toast client-side where needed; check `pnpm build` and one page load of admin |

## Test plan

- [ ] Vitest: Button renders each variant with its role pair; Field ties error and supporting text to the input; CopyField announces success and failure; Dialog confirm button text is the verb passed in
- [ ] Network panel on `/login` (admin) and `/` (app): no third-party request
- [ ] `pnpm design:capture` on the existing routes: pages still render (they are not redesigned yet)

## Verification

- [ ] `pnpm install`, `pnpm test`, `pnpm typecheck`, `pnpm build`, `pnpm admin:acceptance`
- [ ] Update `DESIGN.md` and ADR-009 as listed
