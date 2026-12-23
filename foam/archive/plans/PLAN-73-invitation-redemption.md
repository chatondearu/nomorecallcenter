# PLAN-73 — Invitation redemption page and flow (X-01)

- **Status**: implemented, browser check not run
- **PRD**: [[../../prd/PRD-73-public-site-and-invitation|PRD-73]]
- **GitHub**: [#73](https://github.com/chatondearu/nomorecallcenter/issues/73)
- **Date**: 2026-12-22

## Summary

Add `/rejoindre?invitation=<token>` to `@nmcc/app`: it reads the invitation, shows the sign-up form, creates the account through the existing Better Auth endpoint and ends on the next steps. Fix the `url` the invitation API returns. This closes the server and page half of the Blocker X-01.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../../decisions/ADR-005-auth-model\|ADR-005]] | Invite-only sign-up through Better Auth; no open sign-up; the hooks in `server/lib/auth.ts` stay the only gate |
| [[../../decisions/ADR-009-design-system\|ADR-009]] | Kit components, UnoCSS only, role colours, French copy |
| [[../../decisions/ADR-008-distribution-channels\|ADR-008]] | The app download points at GitHub Releases |
| [[../../decisions/ADR-004-backend-stack\|ADR-004]] | Nuxt / Nitro handlers in `@nmcc/app`, contracts in `doc/` |

Do not violate accepted ADRs without superseding them.

## Scope

### In scope

- `modules/app/app/app.vue` (becomes `<NuxtPage />` host), new `modules/app/app/pages/index.vue` (current landing, moved as is), new `modules/app/app/pages/rejoindre.vue`
- New `modules/app/server/api/invites/by-token/[token].get.ts`; `modules/app/server/api/invites/index.post.ts` (`url`)
- `scripts/auth-acceptance.sh`, `doc/api.md`

### Out of scope

- Landing redesign (#74), admin invitation panel (#81), Android link (#77)
- First admin account UI, e-mail sending, changes to `server/lib/auth.ts` rules

## Technical approach

1. **Pages**: create `pages/`; `app.vue` keeps the shared head and renders `<NuxtPage />`; `pages/index.vue` receives the current template and script unchanged (so #74 rewrites one file).
2. **Read endpoint** `GET /api/invites/by-token/:token`: `getValidInviteByToken` (`server/utils/invites.ts`); valid → `{ email: string | null, expiresAt }`; otherwise 404 with one message. No session required (the invited person has none). Nothing else of the row is returned. The path sits under `by-token/` so it cannot collide with the `/:id` routes #81 adds.
3. **`url`**: in `invites/index.post.ts`, `` `${baseUrl}/rejoindre?invitation=${encodeURIComponent(token)}` `` where `baseUrl` is the public base URL already used there.
4. **Page** (`rejoindre.vue`), states of `design/prototypes/site/02-join.html`:
   - server-side fetch of the read endpoint with the query token; 404 or missing token → state "invalide";
   - form with kit `Field` (Nom; e-mail read-only with supporting text when bound; password with a show / hide button in the trailing slot, `minlength` 8, `autocomplete="new-password"`) and kit `Button` with busy state;
   - submit → `POST /api/auth/sign-up/email` `{ name, email, password, inviteToken }`;
   - failures: map by status and Better Auth error code to the five French messages of the PRD; a refusal about the invitation switches to "invalide"; never print the server text;
   - success → state "compte créé": steps with the GitHub Releases link, `CopyField` with the instance address (public base URL from runtime config, else the request origin), the e-mail just used.
   - head: `robots: noindex`, `referrer: no-referrer`; header shows the brand mark and the instance host.
5. **Acceptance**: extend `scripts/auth-acceptance.sh`: admin creates an invitation → `url` contains `/rejoindre?invitation=` → read endpoint 200 with the bound e-mail → sign-up with the token → read endpoint 404.

## Tasks

- [x] `pages/` host; landing moved unchanged
- [x] Read endpoint with its single refusal
- [x] `url` fix in `POST /api/invites`
- [x] `/rejoindre`: three states, French error mapping, no-referrer, noindex; keep the three account fields in one block of the template: #86 moves them to a shared component for the first-run setup page (PRD-85)
- [x] `auth-acceptance.sh` extended
- [x] `doc/api.md`: read endpoint, `url`

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| The token leaks through the Referer header or logs | `no-referrer` on the page; no third-party resource (fonts are self-hosted by #70); the link to GitHub is on the success state, after the token is consumed |
| The read endpoint tells an attacker which e-mail is invited | Only the holder of a 24-byte random token gets an answer; an invalid token gets the same 404 whatever the reason |
| Sign-up leaves a browser session for the new member | Harmless (no member web area); the page does not rely on it |
| Better Auth error codes differ from what the mapping expects | Read them from a real refusal in the acceptance script before writing the mapping; unknown errors fall back to one generic French sentence |

## Test plan

- [x] Acceptance script: the five steps above
- [ ] Manual or Playwright (`pnpm design:capture` with the new route): form, invalid, success at 375 / 768 / 1440, light and dark
- [ ] Bound invitation with another e-mail typed through the API directly → the page-level message "ne correspond pas à l'invitation" (API refusal and message mapping tested; not seen on the page)

## Verification

- [ ] `pnpm install`, `pnpm smoke`, `pnpm auth:acceptance`, `pnpm test`, `pnpm typecheck`, `pnpm build` (all run except `pnpm smoke`; `auth:acceptance` does the same compose up, health and migrate)
- [x] `design/routes.json` gains `/rejoindre`
