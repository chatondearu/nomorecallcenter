# Configuration

Values consumed by the stack (see also `.env.example`). Copy to `.env` for local
Compose; see [local-development.md](local-development.md) for port conflicts and
`BETTER_AUTH_URL` when testing Android on Wi‑Fi.

| Variable | Used by | Notes |
| -------- | ------- | ----- |
| `DATABASE_URL` | `@nmcc/db` migrate/seed, API | Postgres connection string |
| `POSTGRES_*` | Compose | DB name/user/password/port |
| `API_PORT` | Compose / scripts | Host port for the API (default `3000`) |
| `DOCKER_IMAGE_API` | Compose | API image name/tag (default `nmcc-api`; GHCR e.g. `ghcr.io/<owner>/nmcc-api:main`) |
| `BETTER_AUTH_SECRET` | API | Required in real deployments |
| `NUMBER_HASH_SECRET` | API, `@nmcc/db` migrate | Required. Keys the caller-number hashes; set once ([deployment.md](deployment.md#number-hash-secret)) |
| `BETTER_AUTH_URL` | API | Public base URL for Better Auth; on a phone use your LAN URL (e.g. `http://192.168.x.x:3000`), then `docker compose up -d --force-recreate api` |
| `BOOTSTRAP_ADMIN_EMAIL` | API | Optional; reserves the first (admin) account for this address. Recommended when the instance is reachable from the internet before setup: otherwise whoever opens `/setup` first becomes admin |
| `ARCEP_MAJNUM_URL` | `pnpm lists:seed` | Override MAJNUM CSV URL (default ARCEP extranet) |
| `ARCEP_SEED_FIXTURE` | `pnpm lists:seed` | Set `1` to seed a single `0892` fixture without network |
| `EVENTS_RETENTION_DAYS` | API | Days to keep call events (default `90`); older rows purged/omitted |
| `ADMIN_URL` | API (Better Auth) | Optional public admin origin (e.g. `http://localhost:3001`) added to trusted origins |
| `API_PROXY_TARGET` | `@nmcc/admin` | Upstream API for Nitro `/api/**` proxy (default `http://127.0.0.1:3000`) |
| `NUXT_PUBLIC_API_BASE` | `@nmcc/admin` | Leave empty to use same-origin proxy; set only for special absolute-API setups |
