#!/usr/bin/env node
/**
 * Capture all routes from design/routes.json (cda-design-loop).
 */
import { spawnSync } from 'node:child_process'
import fs from 'node:fs/promises'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import { request } from 'playwright'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const routesPath = path.join(root, 'design', 'routes.json')
const outRoot = path.join(root, 'design', 'shots')

const raw = JSON.parse(await fs.readFile(routesPath, 'utf8'))

function resolveBase(envKey, fallback) {
  const fromEnv = process.env[envKey]
  if (fromEnv)
    return fromEnv.replace(/\/$/, '')
  return fallback.replace(/\/$/, '')
}

function slug(routePath) {
  if (routePath === '/')
    return 'home'
  return routePath.replace(/^\//, '').replace(/\//g, '_')
}

const groups = [
  {
    name: 'site',
    base: resolveBase(raw.site.baseEnv, raw.site.baseDefault),
    paths: raw.site.paths,
    storage: null,
  },
  {
    name: 'admin',
    base: resolveBase(raw.admin.baseEnv, raw.admin.baseDefault),
    paths: raw.admin.paths,
    storage: raw.admin.storageState
      ? path.join(root, raw.admin.storageState)
      : null,
  },
]

await fs.mkdir(outRoot, { recursive: true })

const shotScript = path.join(root, 'scripts', 'cda-design-shot.sh')

function shoot(url, dir, storage, label = url) {
  console.log(`[design:capture] ${label} → ${dir}`)
  const args = [shotScript, url, dir, ...(storage ? [storage] : [])]
  const result = spawnSync('bash', args, { stdio: 'inherit', cwd: root })
  if (result.status !== 0)
    process.exit(result.status ?? 1)
}

/** A fresh invitation made with the admin session: the token is never stored. */
async function createInvitation(adminBase, storageState) {
  const api = await request.newContext({ storageState })
  const response = await api.post(`${adminBase}/api/invites`, { data: {} })
  if (!response.ok())
    throw new Error(`[design:capture] invitation: HTTP ${response.status()} — run pnpm design:auth again`)
  const { token } = await response.json()
  await api.dispose()
  return token
}

const [site, admin] = groups
const session = admin.storage && await fs.access(admin.storage).then(() => admin.storage, () => null)

for (const group of groups) {
  for (const routePath of group.paths) {
    const url = `${group.base}${routePath}`
    if (group.storage && !session)
      console.warn(`[design:capture] skip auth for ${url} — run pnpm design:auth first`)
    shoot(url, path.join(outRoot, group.name, slug(routePath)), group.storage && session)
  }
}

// The join form exists only with a valid invitation; the visitor has no session.
const { invitationPath } = raw.site
if (invitationPath && session) {
  const token = await createInvitation(admin.base, session)
  shoot(
    `${site.base}${invitationPath}?invitation=${token}`,
    path.join(outRoot, site.name, `${slug(invitationPath)}_invited`),
    null,
    `${site.base}${invitationPath}?invitation=…`,
  )
}
else if (invitationPath) {
  console.warn(`[design:capture] skip ${invitationPath} form — run pnpm design:auth first`)
}

console.log(`[design:capture] done → ${outRoot}`)
