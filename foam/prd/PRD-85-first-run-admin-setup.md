# PRD-85 — First-run admin setup and account screens

- **Status**: approved
- **GitHub**: [#85](https://github.com/chatondearu/nomorecallcenter/issues/85) (prototype), [#86](https://github.com/chatondearu/nomorecallcenter/issues/86) (implementation) · epic [#68](https://github.com/chatondearu/nomorecallcenter/issues/68)
- **Date**: 2026-12-22
- **Tags**: #product #design #auth #admin

## Problem

**X-01** (Blocker) ends with: "The first admin account has the same gap." A new instance has no account and no page to create one. The operator runs a hand-written request (`doc/deployment.md` step 4, `README.md`, `doc/local-development.md`), then opens the admin to sign in.

The first planning pass left this out of scope and asked. **Maintainer decision, 2026-12-22** (relayed by the orchestrator): the first admin sign-in and sign-up are in scope. Add screens for first-run admin setup and account creation, likely the same screens as invitation redemption (X-01, #73) and the admin sign-in (#79); a prototype slice first, shared with `site/02-join.html` where possible; then an implementation issue that checks the backend support for the first-admin bootstrap and replaces the documented HTTP request.

## Goals

- [ ] An operator creates the first administrator account on a page of the admin and lands in the console.
- [ ] The admin knows whether to show setup or sign-in.
- [ ] The account fields look and behave the same on setup and on invitation redemption.
- [ ] The documentation describes the page, not a request.

## Non-goals

- A setup secret printed in the logs or a one-time setup link (open question 1).
- Password reset, e-mail verification, two-factor sign-in.
- A member sign-in on the web: members use the app.
- Creating further administrators, changing a role (PRD-79 non-goal).
- The `/rejoindre` flow (PRD-73, #73) and the redesign of `/login` (PRD-79, #79).

## Backend support (checked in the code)

| Need | State | Where |
| ---- | ----- | ----- |
| Create the first account with the admin role | Exists. On an instance with no account the sign-up endpoint gives the `admin` role and opens a session | `modules/app/server/lib/auth.ts:57-70` |
| Reserve the first account for one address | Exists. `BOOTSTRAP_ADMIN_EMAIL`; any other address gets a refusal | `auth.ts:11`, `:84-90`; `doc/configuration.md` |
| Close sign-up after the first account | Exists. Later sign-ups need an invitation | `auth.ts:93-110` |
| Tell a page that the instance has no account | **Missing**. `GET /api/health` returns `ok`, `service`, `ts` only | new read |
| A setup page | **Missing**. The admin has `/login`; its middleware sends every visitor there | `modules/admin/app/middleware/admin.ts` |
| Admin origin allowed to call sign-up | Exists. `ADMIN_URL` and the local admin ports are trusted origins | `auth.ts:13-21` |

The role is decided by counting accounts at sign-up time; two first sign-ups sent at the same instant could both pass the count. The page does not create this; #86 notes it and does not widen it (open question 2).

## Breakdown

| Issue | Scope | Blocked by |
| ----- | ----- | ---------- |
| [#85](https://github.com/chatondearu/nomorecallcenter/issues/85) | Prototype: `design/prototypes/admin/07-setup.html`, one more state on `admin/01-login.html`, hub entry. Validated by the maintainer | none |
| [#86](https://github.com/chatondearu/nomorecallcenter/issues/86) | Setup read, `/setup` page, routing between setup and sign-in, shared account form, documentation | #85, #73, #79, #70 |

Why this order: the prototype needs only the prototype kit, so it starts at once and its validation does not wait for code. The implementation waits for #73 (which builds the account fields for `/rejoindre`; #86 moves them to the shared layer) and for #79 (which rebuilds the auth layout, `/login` and the middleware that #86 extends). Tokens (#69) and the parity check (#84) reach #86 through #79.

## Users & scenarios

| Persona | Scenario |
| ------- | -------- |
| Operator, new instance | Starts the stack, opens the admin, is led to "Créer le compte administrateur", types a name, an address and a password, and arrives on the overview, which tells them to invite members. |
| Operator who reserved the address | Has set `BOOTSTRAP_ADMIN_EMAIL`; a visitor who tries another address reads that this instance is reserved for another address. |
| Visitor on an instance already set up | Opens `/setup` from an old bookmark and is sent to sign-in. |
| Administrator | Opens `/login` as before; nothing about setup is shown. |

## Requirements

### Functional — prototype (#85)

- [ ] `admin/07-setup.html` with the states: form, busy, address refused, password too short, instance unreachable, done, already set up.
- [ ] `admin/01-login.html` gains the state "instance without an account".
- [ ] Account fields identical to `site/02-join.html` (Nom, Adresse e-mail, Mot de passe with show / hide and the 8-character rule); a difference is justified in the page comment.
- [ ] The page says that the first account created here administers the instance.

### Functional — implementation (#86)

- [ ] A public read returns whether the instance needs setup: one boolean. It never returns the reserved address, a count, or anything else.
- [ ] `/setup` in the admin, auth layout, states of the validated prototype; submits name, e-mail and password to the existing sign-up endpoint; on success the session is open and the console is shown.
- [ ] Routing: no account → `/login` and protected routes lead to `/setup`; an account exists → `/setup` leads to `/login`. The check runs on navigation, not on a timer.
- [ ] One account-fields component in the shared layer, used by `/setup` and `/rejoindre`.
- [ ] French messages: address not allowed for this instance, password too short, instance unreachable, instance already set up (someone created the account meanwhile).
- [ ] Documentation: the `curl` step is replaced by the page in `doc/deployment.md`, `README.md`, `doc/local-development.md`; `doc/api.md` describes the read; `doc/configuration.md` presents `BOOTSTRAP_ADMIN_EMAIL` as the way to reserve the first account on an instance reachable from the internet.
- [ ] `scripts/auth-acceptance.sh` keeps using the API and asserts the read before and after the first account.

### Non-functional

- [ ] Kit components, brand logo, `system-*` roles, UnoCSS only; light and dark; 1440 and 375; 44 px targets.
- [ ] `autocomplete="new-password"` on setup, `current-password` on sign-in; the page is `noindex`.
- [ ] `pnpm ui:parity` passes with `/setup` registered against `admin/07-setup.html` (PRD-84).
- [ ] No server text shown to the user; it stays in the console (X-04).

## Related project memory

- ADRs: [[../decisions/ADR-005-auth-model|ADR-005]] (invite-only, first account is the admin), [[../decisions/ADR-009-design-system|ADR-009]], [[../decisions/ADR-004-backend-stack|ADR-004]]
- Audit: [`REPORT.md`](../design-audit/REPORT.md) X-01, X-03, X-04
- Prototypes: [`admin/01-login.html`](../../design/prototypes/admin/01-login.html), [`site/02-join.html`](../../design/prototypes/site/02-join.html); `admin/07-setup.html` arrives with #85
- Depends on: [[PRD-69-design-tokens-and-web-kit|PRD-69]], [[PRD-73-public-site-and-invitation|PRD-73]] (#73), [[PRD-79-admin-console|PRD-79]] (#79), [[PRD-84-ui-parity-check|PRD-84]]

## Open questions

1. An instance reachable from the internet before its first account exists can be claimed by whoever opens `/setup` first. That is already true of the API. This PRD keeps the server rule and documents `BOOTSTRAP_ADMIN_EMAIL`; a setup secret would be a change to ADR-005 and is not planned. The prototype PR asks the maintainer to confirm.
2. The count-then-create race noted above: fix it in #86 only if it is one statement in the existing hook; otherwise open a follow-up issue. **Closed by #103**: while the instance has no account, auth writes run one at a time under a Postgres advisory lock (`handleAuth`).
3. After setup, does the console open on the overview (its fresh-instance empty state invites to create an invitation) or on "Membres et invitations"? The prototype proposes; the maintainer validates.

## Success metrics

- A new instance goes from `docker compose up` to a signed-in administrator with a browser only.
- No `curl` sign-up left in `README.md` and `doc/` outside the API reference and the acceptance scripts.
- `/setup` and `/rejoindre` render the same account fields from one component.

## Implementation pointer

- [[../archive/plans/PLAN-85-first-run-setup-prototype|PLAN-85]]
- [[../archive/plans/PLAN-86-first-run-admin-setup|PLAN-86]]
