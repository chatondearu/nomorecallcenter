# PLAN-85 — Prototype: first-run admin setup

- **Status**: draft
- **PRD**: [[../../prd/PRD-85-first-run-admin-setup|PRD-85]]
- **GitHub**: [#85](https://github.com/chatondearu/nomorecallcenter/issues/85)
- **Date**: 2026-12-22

## Summary

Add the setup page to the admin prototypes and one state to the sign-in prototype, with the same kit and the same account fields as the invitation page. Static HTML; the maintainer validates before #86 starts.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../../decisions/ADR-009-design-system\|ADR-009]] | Generated roles from `assets/tokens.css`, kit classes from `assets/kit.css`, no raw hex, French copy |
| [[../../decisions/ADR-005-auth-model\|ADR-005]] | The first account is the admin; later accounts need an invitation; the page invents no other rule |

Do not violate accepted ADRs without superseding them.

## Scope

### In scope

- `design/prototypes/admin/07-setup.html` (new)
- `design/prototypes/admin/01-login.html` (one state)
- `design/prototypes/index.html` (Admin list)
- `design/prototypes/assets/kit.css` only if a class is missing, and then stated in the PR

### Out of scope

- Product code, `modules/**`, `doc/`
- Changes to `site/02-join.html` other than a label fix needed to keep both pages identical

## Technical approach

1. Copy the frame of `admin/01-login.html`: prototype bar, theme switch, `states` layout, auth card with the brand mark and wordmark symbols.
2. Copy the account fields of `site/02-join.html` (Nom, Adresse e-mail, Mot de passe with the show / hide button and the supporting text of the 8-character rule). Same labels, same `autocomplete`, same error wording.
3. States, one figure each: form · busy (button with the small indicator and "Création…") · address refused ("Cette instance est réservée à une autre adresse." on the e-mail field, with what to do) · password too short (on the field) · instance unreachable (banner, "Réessayer") · done (what was created and the next two steps: invite members, connect the app) · already set up (short text and "Se connecter").
4. Title "Créer le compte administrateur"; one sentence under it: the first account created on this instance administers it.
5. `01-login.html`: state "Instance sans compte": the card says no account exists yet and offers "Créer le compte administrateur". In the product this is a redirect; the state documents the case.
6. Header comment: finding X-01 (first admin), grounding in `modules/app/server/lib/auth.ts` (first account is admin, `BOOTSTRAP_ADMIN_EMAIL`, one refusal), new for the product (the read, the page, the routing), and the three open questions of PRD-85.
7. Hub: add the page to "Admin · 1440 et 375" with its states.

## Tasks

- [ ] `07-setup.html` with seven states
- [ ] `01-login.html` state
- [ ] Hub entry
- [ ] Captures and problem list clean
- [ ] PR text: what to validate, open questions

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| The fields drift from `02-join.html` | Diff the two field blocks before opening the PR; list any difference |
| The "address refused" message reveals that a reserved address exists | It says the instance is reserved, never the address; the same wording goes to #86 |

## Test plan

- [ ] `node design/prototypes/admin/capture.mjs`: no script error, no horizontal overflow, no control under 44 px at 375, light and dark
- [ ] Keyboard: every state reachable from the state switch; show / hide button has a name and a pressed state
- [ ] Contrast of new text / background pairs at least 4.5:1 (roles only, so the STEP0 table applies)

## Verification

- [ ] Captures attached to the PR (1440 and 375, light and dark)
- [ ] The maintainer validates; the PR is not self-merged
