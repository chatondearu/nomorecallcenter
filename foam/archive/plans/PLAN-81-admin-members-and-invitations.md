# PLAN-81 — Admin: members and invitations

- **Status**: draft
- **PRD**: [[../../prd/PRD-79-admin-console|PRD-79]]
- **GitHub**: [#81](https://github.com/chatondearu/nomorecallcenter/issues/81)
- **Date**: 2026-12-22

## Summary

Vertical slice: three admin endpoints (members list, invitations list, revoke) and the "Membres et invitations" page that uses them. The created invitation shows the `/rejoindre` link of #73 and stays reachable in the table. Closes ADM-04 and the admin part of X-01.

## Constraints (from ADRs)

| ADR | Constraint |
| --- | ---------- |
| [[../../decisions/ADR-005-auth-model\|ADR-005]] | Invite-only; only an instance admin creates, lists or revokes invitations; roles are `admin` and `user` |
| [[../../decisions/ADR-009-design-system\|ADR-009]] | Kit components, role colours, French copy |
| [[../../decisions/ADR-004-backend-stack\|ADR-004]] | Nitro handlers in `@nmcc/app`, contracts in `doc/api.md` |

## Scope

### In scope

- New `modules/app/server/api/invites/index.get.ts`, `invites/[id].delete.ts`, `admin/members/index.get.ts`
- `modules/admin/app/pages/invites.vue`
- `scripts/auth-acceptance.sh`, `doc/api.md`, `design/routes.json`

### Out of scope

- A schema change: revoke deletes the unused row; states are derived (`usedAt`, `expiresAt`)
- Removing a member, changing a role, sending e-mail
- The `/rejoindre` page and the `url` format (#73), which this page only displays

## Technical approach

Reference: `design/prototypes/admin/04-members.html`.

1. **`GET /api/admin/members`**: `requireAdminSession`; `users` → `{ id, email, role, createdAt }`, ordered by `createdAt`.
2. **`GET /api/invites`**: `requireAdminSession`; each invitation → `{ id, email, expiresAt, createdAt, state: 'pending' | 'used' | 'expired', usedByEmail, url }`. `url` (same builder as `POST /api/invites` after #73: extract it into `server/utils/invites.ts`) only when `state` is `pending`; the token itself is not returned as a separate field.
3. **`DELETE /api/invites/:id`**: `requireAdminSession`; deletes when `usedAt` is null; 409 when already used; 404 when unknown. A deleted token then fails `getValidInviteByToken`, so `/rejoindre` shows its "n'est plus valable" state.
4. **Page**: title and `PageHeader` "Membres et invitations"; kit `Tabs` or two stacked sections as in the prototype (follow its states `members`, `invitations`); members `DataTable` (Adresse e-mail, Rôle with "Administrateur" pill / "Membre", Inscrit le); invitation form on kit `Field`s — "E-mail (optionnel)" with supporting text "Aucun e-mail n'est envoyé : transmettez le lien vous-même.", "Expire dans (jours)" — and kit `Button`; created panel with `CopyField` (the link), "Il sert une seule fois et expire le …", and the note that it stays in the table; invitations `DataTable` (Destinataire or "Sans destinataire", Expire le, État pill: En attente / Utilisée / Expirée, "Copier le lien", "Révoquer"); revoke `Dialog` "Révoquer l'invitation" naming the recipient, confirm "Révoquer". Errors through `apiErrorMessage` (#79), plus a field-level French message for an out-of-range duration instead of `expiresInDays must be between 1 and 365`.

## Tasks

- [x] Members endpoint
- [x] Invitations list endpoint; shared `inviteUrl()` helper (in `server/utils/invite-view.ts`, free of the database import so it is unit-tested)
- [x] Revoke endpoint
- [x] Page: members table, form, created panel, invitations table, revoke dialog
- [x] `auth-acceptance.sh`: list shows a created invitation as pending with its `url`; revoke; lookup by token then 404; used invitation cannot be revoked; a member gets 403 on the three endpoints
- [x] `doc/api.md`

## Risks & mitigations

| Risk | Mitigation |
| ---- | ---------- |
| The list exposes live invitation links to any admin | Intended (ADM-04: "leaving the page loses it"); admins already mint them. Only pending links are returned |
| Nitro route clash between `invites/[id].delete.ts` and `invites/by-token/[token].get.ts` | Different methods and a static segment; covered by the acceptance script |
| Many expired invitations clutter the table | Sort pending first, then by expiry; no pagination in this issue |

## Test plan

- [x] `pnpm auth:acceptance` with the cases above
- [ ] `pnpm design:capture`: members, invitations, created, revoke dialog at 1440 and 375, light and dark
- [ ] Keyboard and screen reader: the copy button announces "Lien copié"; the dialog returns focus to its row

## Verification

- [ ] `pnpm install`, `pnpm smoke`, `pnpm auth:acceptance`, `pnpm admin:acceptance`, `pnpm test`, `pnpm typecheck`, `pnpm build`
- [ ] `pnpm ui:parity` (#84) passes; `/invites` is registered in `design/parity.json`
