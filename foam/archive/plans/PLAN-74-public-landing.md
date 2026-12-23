# PLAN-74 — Public landing

- **Status**: draft
- **PRD**: [[../../prd/PRD-73-public-site-and-invitation|PRD-73]]
- **GitHub**: [#74](https://github.com/chatondearu/nomorecallcenter/issues/74)
- **Date**: 2026-12-22

## Summary

Rewrite `modules/app/app/pages/index.vue` from the validated landing prototype (v2, showcase): hero, facts, how it works, app screens, privacy, lists, self-host, get the app, footer. Closes SITE-01 to SITE-06.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../../decisions/ADR-009-design-system\|ADR-009]] | UnoCSS only, no new CSS file, kit and brand components, role colours, French copy; Stitch myths stay out (`DESIGN.md` § Correct product framing) |
| [[../../decisions/ADR-008-distribution-channels\|ADR-008]] | Download through GitHub Releases / F-Droid notes |
| [[../../decisions/ADR-010-caller-number-storage\|ADR-010]], [[../../decisions/ADR-011-admin-reveal-is-recorded\|ADR-011]] | The privacy section states what the server sees (prefix, hash), that an admin can reveal one number, and that each reveal is recorded — true only once #72 is merged |
| [[../../decisions/ADR-002-default-list-sources\|ADR-002]] | ARCEP attribution (`NOTICE`, LO 2.0) |

Do not violate accepted ADRs without superseding them.

## Scope

### In scope

- `modules/app/app/pages/index.vue`, page-local components under `modules/app/app/components/` if the file grows past one screenful per section
- `modules/app/public/screens/*.png` (copied from `design/prototypes/site/assets/screens/`)
- Uno shortcuts for the site's expressive layer in `modules/app` (or the shared preset when reusable)
- `design/routes.json` if the capture list changes

### Out of scope

- `/rejoindre` (#73), kit or brand changes, documentation pages, real app captures (follow-up after PRD-75)

## Technical approach

1. Read `design/prototypes/site/01-landing.html` and `site/assets/site.css`. The CSS file is a reference: express it with Uno utilities and a few shortcuts (`site-display`, `site-h2`, `site-band`, `site-split`); the page root carries the `.site` expression of the kit (body 16/24).
2. Sections, ids kept for in-page links: hero (`Ils appellent. Rien ne sonne.`, two CTAs, phone mockup with a screen image), facts, `#fonctionnement`, `#ecrans`, `#vie-privee`, `#listes`, `#heberger` (quick start block, link to `doc/deployment.md`), `#obtenir` (download CTA, `CopyField` with the instance address), footer.
3. Header: brand logo, "Documentation", "Code source". No CTA repeated from the hero (SITE-02).
4. Images: `<img>` with width, height, `alt`, `loading="lazy"` below the fold; light and dark variants through `<picture>` and `prefers-color-scheme`.
5. Motion: only inside `@media (prefers-reduced-motion: no-preference)` (Uno `motion-safe:`).
6. Copy check: go through the prototype's "To confirm before this copy ships" comment (lines 27 to 35) against `README.md`, `android/README.md`, `doc/*.md`, the code and GitHub Releases. List each item and its verdict in the PR. If no release exists, the CTA targets the releases page and says so.
7. Instance address: public base URL from runtime config, else request origin; same source as `/rejoindre`.

## Tasks

- [x] Uno shortcuts for the site layer
- [x] Header, hero, facts
- [x] How it works, app screens
- [x] Privacy, lists
- [x] Self-host, get the app (CopyField), footer
- [x] Copy check written in the PR
- [ ] Screen images copied to `modules/app/public/screens/` (maintainer)
- [ ] Captures 375 / 768 / 1440, light and dark

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| Screens shown are prototype captures, not the shipped app | Stated in the PR and in the epic as a follow-up; the images depict the target of PRD-75 |
| `site.css` effects that Uno cannot express | Prefer dropping the effect to adding a CSS file; a justified exception goes in the PR (ADR-009 constraint) |
| Ten PNG files weigh on the page | Lazy loading, intrinsic sizes; convert to WebP if the build already has a tool for it, else leave |

## Test plan

- [ ] `pnpm design:capture`: `/` at 375 / 768 / 1440, light and dark; no horizontal overflow, no broken image, no console error (same checks as `design/prototypes/site/capture.mjs`)
- [ ] Keyboard: skip link, heading order h1 → h2, every CTA reachable; copy button announces "Adresse copiée"
- [ ] No request to a third party in the network panel

## Verification

- [ ] `pnpm install`, `pnpm test`, `pnpm typecheck`, `pnpm build`, `pnpm smoke`
- [ ] `/rejoindre` still renders
