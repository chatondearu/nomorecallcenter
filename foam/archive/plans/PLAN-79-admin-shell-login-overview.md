# PLAN-79 — Admin: shell, sign-in, overview

- **Status**: in review (captures, `admin:acceptance` and `ui:parity` not run by the worker)
- **PRD**: [[../../prd/PRD-79-admin-console|PRD-79]]
- **GitHub**: [#79](https://github.com/chatondearu/nomorecallcenter/issues/79)
- **Date**: 2026-12-22

## Summary

First admin slice. Rebuild the frame (sidebar, mobile menu, titles, error page), the sign-in page and the overview on the kit, and add the composable that turns API failures into French sentences. No API change.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../../decisions/ADR-009-design-system\|ADR-009]] | Kit components, UnoCSS only, role colours, web density profile |
| [[../../decisions/ADR-005-auth-model\|ADR-005]] | Admin session required on every page but `/login`; `?error=admin` when a member signs in |
| [[../../decisions/ADR-006-mvp-stats-surface\|ADR-006]] | Overview shows the existing counters (7 d, 30 d, proposals); no new metric |

## Scope

### In scope

- `modules/admin/app/layouts/default.vue`, `layouts/auth.vue`, `app.vue`, new `error.vue`
- `modules/admin/app/pages/login.vue`, `pages/index.vue`
- `modules/admin/app/composables/useApi.ts`, new `modules/shared/app/utils/apiErrorMessage.ts` + its test (French error mapping; `@nmcc/admin` has no test runner, `@nmcc/shared` has vitest), `modules/admin/nuxt.config.ts` (title template)
- `scripts/admin-acceptance.sh` if it asserts page text; `design/routes.json`

### Out of scope

- `pages/proposals.vue` (#80), `pages/invites.vue` (#81), `pages/events.vue` (#82) beyond what the new layout forces to compile
- Any file under `modules/app/server/`
- First-run setup: the `/setup` page and the redirect from `/login` on an instance without an account belong to #86, which extends the auth layout and `middleware/admin.ts` left by this issue

## Technical approach

Reference: `design/prototypes/admin/01-login.html`, `02-overview.html`, and the shell drawn on every admin prototype page.

1. **Shell**: `BrandLogo` in the sidebar head; kit `NavItem`s with the brand icons: Vue d'ensemble (`/`), Modération (`/proposals`), Membres et invitations (`/invites`), Événements (`/events`); "Se déconnecter" as a text button (X-03); below `md`, the menu button and every item are at least 44 px high (ADM-13); skip link, `aria-current`, `aria-expanded` kept.
2. **Titles and errors** (ADM-12): `titleTemplate: '%s · nomorecallcenter'` and `useHead({ title })` per page (set the titles of the three untouched pages too: one line each); `error.vue` in French with a link back to the overview.
3. **Sign-in**: kit `Field` (error bound to the field) and `Button` (`busy`); states idle / busy / error / `?error=admin`; keep `type`, `autocomplete`, focus on error.
4. **Overview** (ADM-08, 10): queue card first (count of pending proposals, "Examiner" → `/proposals`; neutral wording when zero); a `DataTable` "Appels" with rows Analysés / Bloqués / Autorisés and columns 7 j / 30 j; "mis à jour à HH:MM:SS". Keep the last successful data in a ref: on a failed poll, show a stale banner with that time instead of replacing the content (`index.vue:94-101` today). Fresh instance (all zeros): `EmptyState`.
5. **French errors** (X-04): a pure function `apiErrorMessage(error)` in the shared layer → sentence per status (401, 403, 404, 409, 422 / 400, 5xx, network); `useApi.ts` exposes it and logs the server `statusMessage` with `console.warn`. Pages touched here use it; #80 to #82 use it in theirs.
6. **Roles only** (X-05): replace `text-primary`, `bg-primary`, `text-error` in these files with `system-*` roles.

## Tasks

- [x] Shell with logo, NavItems, 44 px targets, "Se déconnecter"
- [x] Title template, per-page titles, French `error.vue`
- [x] Sign-in on kit Field and Button
- [x] Overview: queue card, Appels table, update time, stale banner, empty state
- [x] `apiErrorMessage` in the shared layer, wired into `useApi.ts`
- [ ] Captures 1440 and 375, light and dark

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| The other three pages look inconsistent until their issues land | Expected; they keep working. Only their title line is touched here |
| `admin-acceptance.sh` matches old copy ("Déconnexion") | Update the script's expectations with the copy |

## Test plan

- [ ] `pnpm admin:acceptance`
- [ ] Vitest (`@nmcc/shared`) for `apiErrorMessage`: each status gives its sentence; unknown gives the generic one
- [ ] `pnpm design:capture`: `/login` (idle, error), `/` (data, stale by stopping the API, fresh instance) at 1440 and 375, light and dark
- [ ] Keyboard: skip link, menu open / close with `aria-expanded`, focus visible on every control

## Verification

- [ ] `pnpm install`, `pnpm test`, `pnpm typecheck`, `pnpm build`, `pnpm admin:acceptance`
- [ ] `pnpm ui:parity` (#84) passes; `/` is registered in `design/parity.json` (`/login` is registered by #84)
