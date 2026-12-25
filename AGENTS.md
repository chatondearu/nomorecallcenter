# Agent guide

<!-- agents-setup:managed -->

## Mandatory workflow

Every feature, fix, or decision that affects product, architecture, or design
must follow this sequence:

1. Follow the foam protocol (`cda-foam` § Protocol): read this file and
   `foam/index.md`, search ADRs/PRDs/plans and GitHub issues/PRs, confront the
   proposal with recorded decisions, cite sources.
2. Any feature or fix requested in chat — one subject or several — goes through
   `cda-dev` intake (`cda-dev/prompts/intake.md`): one round of questions, a
   breakdown, GO. A single child issue is fine. Do not start coding from chat,
   except a trivial fix (typo, one file and about 20 lines, no product decision):
   branch → commit → PR. Lane routing source:
   `cdamux/crates/cda-hook/src/kiss.rs` (`ROUTING` / `ORCH_ROUTING`).
3. For non-trivial scope, before coding a Kanban issue, `foam/prd/PRD-<n>-*.md` and
   `foam/plans/PLAN-<n>-*.md` exist (create the missing ones). A fast-lane Ready
   issue may use its triage agent brief instead (`cda-dev`, `cda-triage`).
4. After shipping or deciding: update foam (ADR, PRD status, feature lists) and
   refresh this file when stack or skills change.

Skills: **cda-foam**, **cda-prd**, **cda-plan**,
**cda-dev**, **cda-graph**, **cda-kanban**, **cda-doc-hygiene**,
**cda-agents**, **cda-commit**, **cda-review**.

## Project memory (foam)

| Path | Purpose |
| ---- | ------- |
| `foam/index.md` | Map of Content — start here |
| `foam/decisions/` | Architecture Decision Records |
| `foam/prd/` | Product requirements |
| `foam/plans/` | Implementation checklists |
| `foam/board/` | Kanban execution status (ADR-016) |

Sync feature lists: `cda-foam/scripts/import-kanban.sh`.

Cursor rule (if present): `.cursor/rules/product-memory.mdc`.

## Skills by context

| When | Skill |
| ---- | ----- |
| Bootstrap / update this file | `cda-agents` |
| ADRs, foam graph, import kanban | `cda-foam` |
| Project memory in a Fluffmind vault (`.fluffmind.toml` at the repo root) | `cda-fluffmind` |
| PRD from Kanban issue | `cda-prd` |
| Implementation plan from PRD | `cda-plan` |
| Feature / fix request in chat (one or many) → intake, PRs | `cda-dev` |
| Interactive cdamux orchestrator session | `cda-orchestrator` |
| Graph orchestration (parallel workers, graph-plan) | `cda-graph` |
| Issues, board, PRs, milestones | `cda-kanban` |
| Foam / PRD / plan layout verify | `cda-doc-hygiene` |
| Commits | `cda-commit` |
| Code review | `cda-review` |
| UI design: bold, anti-slop, brand DESIGN.md, a11y/UX audit | `cda-design` |
| Visual design pass (screenshot loop) | `cda-design-loop` |
| UX critique citing principles (Norman, Nielsen, HIG…) | `cda-design-principles` |
| User-facing `doc/` | `cda-docs` |
| Library docs | `cda-context7` |
| Open a URL in Zen | `cda-browser` |
| Nix / direnv projects | `nix-develop-shell`, `nix-direnv-setup` |


## Stack — Fullstack

- Web: Vue/Nuxt conventions (see web overlay).
- API: document contracts and `doc/` (see api overlay).
- Infra: host/Mise/direnv bare; `nix develop` last resort (see infra overlay).

<!-- /agents-setup:managed -->

## Project-specific notes

- Stack (ADR-004): pnpm workspaces under `modules/*` — `@nmcc/db`, `@nmcc/shared`, `@nmcc/app`, `@nmcc/admin`; Android under `android/`.
- Toolchain: Mise (`mise.toml`, ADR-013) — `mise install`, then `mise activate` or `mise exec -- …`; `.envrc` no longer loads the flake. `flake.nix` stays for JDK 17, Android SDK 36, emulator, postgres: `nix develop -c …` for `android/` builds and as hermetic fallback.
- Design (ADR-009): `DESIGN.md` + `design/tokens/source.json` seed `#1A6352`; `pnpm tokens:generate` writes `design/tokens/md3-colors.json`, Android `Color.kt` and the prototype `tokens.css` (never hand-edit; `pnpm tokens:check`); UnoCSS MD3 in `@nmcc/shared`.
- Brand (ADR-012): SVG sources in `design/prototypes/brand/`; derived copies say so in a header comment (Android `res/` and `ui/brand/`, web `Brand*` / `Nmcc*` / `ProtectionLight` in `@nmcc/shared`). Edit the SVG first; `brand.test.ts` compares the web sprite and illustrations with `icons.svg`.
- Acceptance checks (need docker; run those your change touches): `pnpm smoke` (compose up → `GET /api/health` → drizzle migrate). Auth: `pnpm auth:acceptance`. Lists: `pnpm lists:acceptance`. Rules: `pnpm rules:acceptance`. Stats: `pnpm stats:acceptance`. Admin UI: `pnpm admin:acceptance`. UI parity (ADR-013 of this repo; needs JDK and Android SDK): `nix develop -c pnpm ui:parity`; Android and admin slices register their screens in `design/parity.json`; an Android screen also goes in `ScreenCaptureTest` (JVM product shot, no emulator). A pair marked `emptyInstance` (`/setup`) is captured before the first account. **Local dev:** `doc/local-development.md`. **Design loop (`cda-design-loop`):** `pnpm dev:design` → `pnpm design:auth` → `pnpm design:capture` (`design/routes.json`). **Android eyes:** `pnpm android:emulator:daemon` → `pnpm android:design:capture` (`design/android-emulator.md`). Android: `cd android && ./gradlew :matcher:test :app:assembleDebug`.
- Android variants (ADR-017): `github` (default, SMS filter) and `play` (no SMS, HTTPS only); SMS code lives in `android/app/src/github/`. Unit tests per variant: `:app:testGithubDebugUnitTest`, `:app:testPlayDebugUnitTest` (parity scripts use `github`).
- Android signing (ADR-015, `doc/android-release.md`): `nix develop -c pnpm android:release` (GitHub APK) and `pnpm android:bundle` (Play AAB, upload key); keys sops-encrypted in `secrets/`; installed id is `net.neomatix.nmcc` (debug: `net.neomatix.nmcc.debug`), `namespace` and source packages stay `fr.chatondearu.nmcc`. Test: `pnpm android:signing:test`.
- License: AGPL-3.0-only (`LICENSE`); list attribution `NOTICE` (ARCEP numbering plan → CC BY-SA). ARCEP lists (ADR-016): edit `modules/db/data/arcep-lists.json`, raise `bundleRevision`, `pnpm lists:bundle` (never hand-edit the Android `default_list.json`).
- OCI: `modules/{app,admin,db}/Dockerfile` + `.github/workflows/oci.yml` → GHCR `nmcc-api`, `nmcc-admin`, `nmcc-migrate` (one-shot drizzle migrate); compose `DOCKER_IMAGE_API`.

## Verify

cdamux and cda-dev run the block below as is (`bash -euo pipefail`, no docker).
Keep prose out of it; acceptance and local-dev commands are listed above.

```bash
pnpm install
pnpm run test
pnpm run typecheck
```
