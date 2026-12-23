# PLAN-86 — First-run admin setup

- **Status**: in review
- **PRD**: [[../../prd/PRD-85-first-run-admin-setup|PRD-85]]
- **GitHub**: [#86](https://github.com/chatondearu/nomorecallcenter/issues/86)
- **Date**: 2026-12-22

## Summary

Vertical slice: a public read that says whether the instance needs setup, a `/setup` page in the admin that creates the first account through the existing sign-up endpoint, routing between setup and sign-in, the account fields as one shared component, and the documentation switched from a `curl` request to the page.

**Before starting**: the prototype of #85 is validated. Follow the validated page where it differs from this plan.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../../decisions/ADR-005-auth-model\|ADR-005]] | The first account is the admin; `BOOTSTRAP_ADMIN_EMAIL` may reserve it; later accounts need an invitation. No change to these rules |
| [[../../decisions/ADR-009-design-system\|ADR-009]] | Kit components, UnoCSS only, role colours, French copy |
| [[../../decisions/ADR-004-backend-stack\|ADR-004]] | Nitro handlers in `@nmcc/app`, contracts in `doc/api.md` |

Do not violate accepted ADRs without superseding them.

## Scope

### In scope

- New `modules/app/server/api/setup.get.ts` (name to confirm against the existing route style); `server/utils/invites.ts` already exports `countUsers`
- New `modules/admin/app/pages/setup.vue`; `modules/admin/app/middleware/admin.ts`; `composables/useAdminSession.ts` (a `signUp` function); `pages/login.vue` (redirect only)
- New `modules/shared/app/components/AccountFields.vue` and its test; `modules/app/app/pages/rejoindre.vue` switched to it
- `doc/deployment.md`, `README.md`, `doc/local-development.md`, `doc/api.md`, `doc/configuration.md`
- `scripts/auth-acceptance.sh`, `design/routes.json`, `design/parity.json`

### Out of scope

- `modules/app/server/lib/auth.ts` rules (read only, unless open question 2 of the PRD is one statement)
- A setup secret, password reset, e-mail verification
- The sign-in page design (#79)

## Technical approach

Reference: `design/prototypes/admin/07-setup.html` (from #85), `admin/01-login.html`, `site/02-join.html`.

1. **Read.** `GET /api/setup` → `{ needsSetup: boolean }`, computed as `countUsers() === 0`. No session required, no other field, `Cache-Control: no-store`. It reveals what the sign-up endpoint already reveals by its behaviour.
2. **Shared fields.** Move the field block #73 wrote for `/rejoindre` into `AccountFields.vue` in `@nmcc/shared`: props for the bound e-mail (read-only with its supporting text), `v-model` for name, e-mail and password, per-field error, the show / hide button in the `Field` trailing slot, `minlength` 8, `autocomplete="new-password"`. `/rejoindre` keeps its behaviour; its acceptance and captures must not change.
3. **Page.** `pages/setup.vue`, `layout: 'auth'`, title "Créer le compte administrateur". Submit → `signUp(name, email, password)` in `useAdminSession` (`POST /api/auth/sign-up/email`, then `refresh()`), then `navigateTo('/')` or the destination the validated prototype chose (PRD open question 3). States as in the prototype.
4. **Refusals.** Map by status and by which rule can fire on an empty instance: 403 on an empty instance → the address is not the one this instance is reserved for (message on the e-mail field; never print an address); 403 after `needsSetup` turned false meanwhile → "Cette instance a déjà un compte administrateur." with "Se connecter"; password rule → on the field; network → banner with "Réessayer". To tell the two 403 apart, read `/api/setup` again after a refusal. Server text goes to `console.warn` through `apiErrorMessage` (#79).
5. **Routing.** In `middleware/admin.ts`: read `/api/setup` once per navigation to `/login`, `/setup` or a protected route when there is no session (`useState` cache cleared after a successful setup). `needsSetup` → `/setup`; `/setup` when `needsSetup` is false → `/login`. A failed read does not redirect: `/login` shows its unreachable message.
6. **Documentation.** Replace the bootstrap `curl` step by "open the admin and create the administrator account" in `doc/deployment.md` (step 4, and reorder so the admin starts before that step), `README.md` (lines around the first sign-up) and `doc/local-development.md` ("Clean auth bootstrap"); keep the invitation `curl` only where the document is about the API. `doc/configuration.md`: `BOOTSTRAP_ADMIN_EMAIL` reserves the first account; recommend it when the instance is reachable before setup. `doc/api.md`: the read.
7. **Acceptance.** `auth-acceptance.sh`: after the volume wipe `GET /api/setup` says `true`; after the first sign-up it says `false`. The script keeps the API calls it has.
8. **Parity.** Register `/setup` with `admin/07-setup.html` in `design/parity.json`; add `/setup` to `design/routes.json` (captured before any account exists: the capture script needs an empty instance for this route, or the pair is captured in a first pass before `design:auth`).

## Tasks

- [x] `GET /api/setup` and its acceptance assertions
- [x] `AccountFields.vue` in the shared layer; `/rejoindre` switched; test on the bound-e-mail and error wiring
- [x] `signUp` in `useAdminSession`; `pages/setup.vue` with every state
- [x] Middleware routing between setup and sign-in
- [x] French refusal messages
- [x] Documentation: three guides, API reference, configuration
- [ ] `design/routes.json`, `design/parity.json` (done); `pnpm ui:parity` green (not run)

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| An exposed instance is claimed by a stranger before the operator | Unchanged server rule; the page states what it does; `doc/configuration.md` recommends `BOOTSTRAP_ADMIN_EMAIL`; PRD open question 1 for the maintainer |
| Two simultaneous first sign-ups both become admin | Existing behaviour of the count in `auth.ts`; PRD open question 2: fix if trivial, else a follow-up issue named in the PR |
| Moving the fields breaks `/rejoindre` | `pnpm auth:acceptance` and the `/rejoindre` captures of #73 must be unchanged |
| The setup route cannot be captured once an account exists | Capture it in a first pass on an empty database (step 8) |
| Admin served on another origin than the API | `ADMIN_URL` is already a trusted origin; check sign-up from the admin origin in the acceptance run |

## Test plan

- [x] `pnpm auth:acceptance`: read true → sign-up → read false; a second sign-up without invitation is still refused
- [x] Vitest (`@nmcc/shared`): `AccountFields` read-only bound e-mail, error tied to its field, password toggle
- [ ] Manual on an empty database: `/login` leads to `/setup`; create the account; the console opens; `/setup` now leads to `/login`
- [ ] With `BOOTSTRAP_ADMIN_EMAIL` set: another address gets the reserved message and no account
- [ ] Captures of `/setup` states at 1440 and 375, light and dark

## Verification

- [ ] `pnpm install`, `pnpm smoke`, `pnpm auth:acceptance`, `pnpm admin:acceptance`, `pnpm test`, `pnpm typecheck`, `pnpm build`, `pnpm ui:parity`
- [ ] Update foam: PRD-85 status, `foam/index.md`
