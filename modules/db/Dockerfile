# syntax=docker/dockerfile:1
# DB migration image. Build context: monorepo root.

FROM node:22-bookworm-slim AS base

ENV PNPM_HOME="/pnpm"
ENV PATH="$PNPM_HOME:$PATH"
ENV CI=true
ENV COREPACK_HOME="/var/cache/corepack"
ENV XDG_CACHE_HOME="/var/cache/xdg"
ENV PNPM_PACKAGE_IMPORT_METHOD=copy

RUN apt-get update \
  && apt-get install -y --no-install-recommends ca-certificates wget \
  && rm -rf /var/lib/apt/lists/* \
  && mkdir -p "$COREPACK_HOME" "$XDG_CACHE_HOME" "$PNPM_HOME" \
  && corepack enable \
  && corepack prepare pnpm@10.15.0 --activate \
  && chmod -R a+rwX "$COREPACK_HOME" "$XDG_CACHE_HOME"

# One-shot migration runner: applies drizzle migrations to DATABASE_URL, then exits.
WORKDIR /workspace

COPY package.json pnpm-lock.yaml pnpm-workspace.yaml tsconfig.base.json ./
COPY modules/db ./modules/db

RUN --mount=type=cache,id=nmcc-pnpm-store,target=/pnpm/store \
  pnpm install --frozen-lockfile --filter @nmcc/db...

RUN chown -R node:node /workspace
USER node

CMD ["pnpm", "--filter", "@nmcc/db", "drizzle:migrate"]
