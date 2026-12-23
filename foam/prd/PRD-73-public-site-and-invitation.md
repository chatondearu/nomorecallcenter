# PRD-73 — Public site and invitation redemption

- **Status**: approved
- **GitHub**: [#73](https://github.com/chatondearu/nomorecallcenter/issues/73) (invitation page, X-01), [#74](https://github.com/chatondearu/nomorecallcenter/issues/74) (landing) · epic [#68](https://github.com/chatondearu/nomorecallcenter/issues/68)
- **Date**: 2026-12-22
- **Tags**: #product #design #auth

## Problem

**X-01, Blocker.** An invited person cannot join. The admin shows a raw token; the API's `url` targets a POST endpoint; neither the app nor the web has a sign-up screen. Joining an instance needs a hand-written HTTP request.

**SITE-01 to SITE-06.** `/` is the root of every instance and its usual visitor is an invited member. The page describes the stack, never says that the product blocks cold calls, offers no download, mixes operator and member steps, and shows the instance address in an editable field named differently from the app.

The maintainer decided that an invitation is redeemed on a web page of the instance (decision 2) and validated both prototypes.

## Goals

- [ ] An invitation link opens a page where the invited person creates their account and learns what to do next.
- [ ] The landing says what the product does, how to get the app, what the instance sees and how to host one.

## Non-goals

- The first admin account (X-01, last sentence). The maintainer put it in scope on 2026-12-22; it is [[PRD-85-first-run-admin-setup|PRD-85]] (#85 prototype, #86 implementation), not this PRD. #86 reuses the account fields of `/rejoindre`.
- Sending the invitation by e-mail.
- Web sign-in for members, a member area, password reset.
- Documentation pages, a blog, analytics.
- The admin side of the invitation (issue #81) and the app's "J'ai une invitation" (issue #77).

## Backend support for X-01 (checked in the code)

| Need | State | Where |
| ---- | ----- | ----- |
| Create the account with an invitation | Exists. `POST /api/auth/sign-up/email` takes `name`, `email`, `password`, `inviteToken`; refuses a missing, unknown, used or expired token and an e-mail that differs from the bound one; consumes the invitation after sign-up | `modules/app/server/lib/auth.ts:76-125` |
| Read an invitation before showing the form | **Missing**. The page needs: valid or not, bound e-mail, expiry | new endpoint |
| A link that opens a page | **Wrong**. `url` is `…/api/auth/sign-up/email?invite=<token>` | `server/api/invites/index.post.ts:46` |
| A place for the page | **Missing**. `@nmcc/app` has `app/app.vue` and no `pages/` | `modules/app/app/` |

The server gives one refusal for an unknown, used or expired token, so the page cannot tell which it was; the prototype's single "n'est plus valable" state matches that and is kept.

## Breakdown

| Issue | Scope | Order |
| ----- | ----- | ----- |
| [#73](https://github.com/chatondearu/nomorecallcenter/issues/73) | `/rejoindre`, invitation read endpoint, `url` fix, `pages/` in `@nmcc/app` | First of the two, and first among the fixes with ADM-01. Blocked by the kit (#70) and the brand (#71). |
| [#74](https://github.com/chatondearu/nomorecallcenter/issues/74) | Landing | After #73 (both own `modules/app/app/`), and after #72 (its privacy copy states that reveals are recorded). |

## Users & scenarios

| Persona | Scenario |
| ------- | -------- |
| Invited person | Opens the link from a message, sees which instance invites them and until when, types a name and a password, gets "Compte créé" and three steps. |
| Invited person, late | Opens an expired or used link and reads what happened and whom to ask. |
| Member | Opens `/` to find the app download and the instance address to paste in the app. |
| Curious visitor | Understands in the hero what the product does and what the server sees. |
| Future operator | Finds the self-host section with a quick start. |

## Requirements

### Functional — invitation page (#73)

- [ ] `GET /rejoindre?invitation=<token>` with the three states of [`02-join.html`](../../design/prototypes/site/02-join.html): form, invitation no longer valid, account created.
- [ ] Form: Nom, Adresse e-mail (read-only with its supporting text when the invitation is bound, editable otherwise), Mot de passe (8 characters minimum, show / hide), "Créer mon compte"; the expiry date in words; a link to the landing's privacy section.
- [ ] Read endpoint: for a valid token returns the bound e-mail or null and the expiry; otherwise one 404. It reveals nothing else about the invitation.
- [ ] Sign-up goes through the existing endpoint with `inviteToken`. Refusals map to French messages: invitation no longer valid (switch to that state), e-mail does not match the invitation, e-mail already has an account, password too short, instance unreachable.
- [ ] Success: "Compte créé", then (1) install the app, link to GitHub Releases (ADR-008), (2) connect the instance, with a `CopyField` "Adresse de l'instance" holding this instance's public address and the e-mail just used, (3) activate call filtering.
- [ ] `POST /api/invites` returns `url` = `<public base URL>/rejoindre?invitation=<token>`.
- [ ] `app.vue` becomes a page host; the current landing moves to `pages/index.vue` unchanged.

### Functional — landing (#74)

- [ ] Sections of [`01-landing.html`](../../design/prototypes/site/01-landing.html) v2, in order: hero, facts, how it works, app screens, privacy ("who sees what"), lists, self-host with quick start, get the app with the instance address, footer.
- [ ] Hero as in the prototype: "Ils appellent. Rien ne sonne." and its lead sentence (the copy of the validated page wins over the wording the audit proposed in SITE-01); primary CTA "Obtenir l'application", secondary "Héberger une instance"; header without the duplicated CTAs.
- [ ] Member steps (Installer, Saisir l'adresse et l'invitation, Activer le filtrage) separate from operator steps.
- [ ] Instance address as a read-only `CopyField`, "Copier l'adresse", "Adresse copiée".
- [ ] Footer: Code source, Licence AGPL-3.0, Données ARCEP, Confidentialité.
- [ ] The prototype's "To confirm before this copy ships" list is resolved item by item against the code; untrue sentences are rewritten.
- [ ] App screen images: the prototype's captures are copied into the app's public folder; they are replaced by captures of the real app once PRD-75 has shipped (follow-up, not this issue).

### Non-functional

- [ ] The invitation token is a secret in a URL: the join page sets `Referrer-Policy: no-referrer`, loads no third-party resource, and is `noindex`.
- [ ] Kit components, brand components, `system-*` roles, UnoCSS only (the prototype's `site.css` is a reference to translate, not a file to copy).
- [ ] Light and dark; 375, 768, 1440; no horizontal overflow; motion only when the user has not asked to reduce it.
- [ ] French copy with the glossary terms (Adresse de l'instance, Filtrage d'appels, Liste partagée, Liste ARCEP, Bloqué).

## Related project memory

- ADRs: [[../decisions/ADR-005-auth-model|ADR-005]] (invite-only), [[../decisions/ADR-008-distribution-channels|ADR-008]], [[../decisions/ADR-009-design-system|ADR-009]], [[../decisions/ADR-010-caller-number-storage|ADR-010]], [[../decisions/ADR-011-admin-reveal-is-recorded|ADR-011]], [[../decisions/ADR-002-default-list-sources|ADR-002]]
- Audit: [`REPORT.md`](../design-audit/REPORT.md) X-01, SITE-01 to SITE-06, part 4 decision 2
- Prototypes: [`site/02-join.html`](../../design/prototypes/site/02-join.html), [`site/01-landing.html`](../../design/prototypes/site/01-landing.html), [`site/assets/site.css`](../../design/prototypes/site/assets/site.css)
- Depends on: [[PRD-69-design-tokens-and-web-kit|PRD-69]], [[PRD-71-brand-identity|PRD-71]], [[PRD-72-shared-list-proposal-and-recorded-reveal|PRD-72]]

## Open questions

1. Closed: the maintainer answered on 2026-12-22 that the first admin account is in scope; see PRD-85.
2. The landing prototype left one sentence out on purpose: whether events analysed before sign-in should be uploaded (offline queue of `EventReporter.kt`) is a product question the landing does not answer. Not needed to ship.

## Success metrics

- A person holding only an invitation link ends with an account and the app connected, with no tool but a browser and the phone.
- `pnpm auth:acceptance` creates an invitation and redeems it through the same calls the page makes.
- The landing passes the audit's own check: it answers "what is this, what can I do here" above the fold.

## Implementation pointer

- [[../archive/plans/PLAN-73-invitation-redemption|PLAN-73]]
- [[../archive/plans/PLAN-74-public-landing|PLAN-74]]
