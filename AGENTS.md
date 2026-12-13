# Agent guide

<!-- agents-setup:managed -->

## Mandatory workflow

Every feature, fix, or decision that affects product, architecture, or design
must follow this sequence:

1. Read this `AGENTS.md`, then `foam/index.md` (if present).
2. Search **foam** (`foam/decisions/`, `foam/prd/`, `foam/plans/`) for related ADRs and specs.
3. Search **GitHub** for overlap before starting work:
   ```bash
   gh issue list --state all --search "keywords" --limit 20
   gh pr list --state all --search "keywords" --limit 20
   ```
4. If an issue, PR, ADR, or PRD already covers the topic — **read it** and
   confront the new proposal with recorded decisions. Cite sources.
5. For non-trivial scope: ensure a Kanban issue, PRD (`foam/prd/`), and plan
   (`foam/plans/`) exist or create them before coding.
6. After shipping or deciding: update foam (ADR, PRD status, feature lists) and
   refresh this file when stack or skills change.

Skills: **cda-foam**, **cda-prd**, **cda-plan**,
**cda-dev**, **cda-kanban**,
**cda-agents**, **git-commit**, **code-reviewer**.

## Project memory (foam)

| Path | Purpose |
| ---- | ------- |
| `foam/index.md` | Map of Content — start here |
| `foam/decisions/` | Architecture Decision Records |
| `foam/prd/` | Product requirements |
| `foam/plans/` | Implementation checklists |
| GitHub Project | Kanban execution status |

Sync feature lists: `cda-foam/scripts/import-kanban.sh`.

Cursor rule (if present): `.cursor/rules/product-memory.mdc`.

## Skills by context

| When | Skill |
| ---- | ----- |
| Bootstrap / update this file | `cda-agents` |
| ADRs, foam graph, import kanban | `cda-foam` |
| PRD from Kanban issue | `cda-prd` |
| Implementation plan from PRD | `cda-plan` |
| Multi-task chat batch → epic + parallel PRs | `cda-dev` |
| Issues, board, PRs, milestones | `cda-kanban` |
| Commits | `git-commit` |
| Code review | `code-reviewer` |
| Bold creative UI | `frontend-design` |
| Anti-slop landings / redesigns | `design-taste-frontend` |
| Brand DESIGN.md templates | `cda-design-md` |
| UI a11y / UX audit | `web-design-guidelines` |
| User-facing `doc/` | `technical-docs-sync` |
| Library docs | `context7` |
| Nix / direnv projects | `nix-develop-shell`, `nix-direnv-setup` |


<!-- /agents-setup:managed -->

## Project-specific notes

- Stack (ADR-004): pnpm workspaces under `modules/*` — `@nmcc/db`, `@nmcc/shared`, `@nmcc/app`, `@nmcc/admin`; Android under `android/`.
- Nix/direnv: `flake.nix` + `.envrc` — Node 22, pnpm, JDK 17, Android SDK 35, docker-compose. After clone: `direnv allow`. Daily Node/pnpm: Mise (`mise.toml`, ADR-013) — `mise install` then `mise exec -- …`; keep the flake; `nix develop -c …` only as hermetic fallback.
- Design (ADR-009): `DESIGN.md` + `design/tokens/md3-colors.json` seed `#1A6352`; UnoCSS MD3 in `@nmcc/shared`.
- Verify: `pnpm install` → `pnpm smoke` (compose up → `GET /api/health` → drizzle migrate). Auth: `pnpm auth:acceptance`. Lists: `pnpm lists:acceptance`. Rules: `pnpm rules:acceptance`. Stats: `pnpm stats:acceptance`. Admin UI: `pnpm admin:acceptance`. **Local dev:** `doc/local-development.md`. **Design loop (`cda-design-loop`):** `pnpm dev:design` → `pnpm design:auth` → `pnpm design:capture` (`design/routes.json`). **Android eyes:** `pnpm android:emulator:daemon` → `pnpm android:design:capture` (`design/android-emulator.md`). Android: `cd android && ./gradlew :matcher:test :app:assembleDebug`.
- License: AGPL-3.0-only (`LICENSE`); list attribution `NOTICE` (ARCEP LO 2.0 → CC BY-SA).
- OCI: `modules/app/Dockerfile` + `.github/workflows/oci-api.yml` → GHCR `nmcc-api`; compose `DOCKER_IMAGE_API`.
