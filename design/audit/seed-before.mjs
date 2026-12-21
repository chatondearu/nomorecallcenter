#!/usr/bin/env node
/**
 * Demo data for the "before" captures (design audit phase 2, step 0).
 * Run against the dev API started by `pnpm dev:design`, on a throwaway database:
 *
 *   node design/audit/seed-before.mjs
 *
 * Creates the design admin (same credentials as scripts/design-admin-auth.mjs),
 * one invited member, call events and pending proposals. Safe to re-run: it
 * signs in when the accounts exist and skips the data when the feed is not empty.
 * Phone numbers come from the ARCEP ranges reserved for fiction.
 */
const base = (process.env.DEV_URL_SITE || 'http://127.0.0.1:3000').replace(/\/$/, '')
const admin = {
  name: 'Admin',
  email: process.env.DESIGN_ADMIN_EMAIL || 'admin@example.com',
  password: process.env.DESIGN_ADMIN_PASSWORD || 'AdminPass123!',
}
const member = { name: 'Camille', email: 'camille@example.com', password: 'MemberPass123!' }

/** Minimal cookie jar: one per account. */
function client() {
  let cookie = ''
  return async (path, body) => {
    const res = await fetch(`${base}${path}`, {
      method: body === undefined ? 'GET' : 'POST',
      headers: { 'content-type': 'application/json', 'origin': base, ...(cookie ? { cookie } : {}) },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
    const set = res.headers.getSetCookie()
    if (set.length)
      cookie = set.map(line => line.split(';')[0]).join('; ')
    const text = await res.text()
    return { ok: res.ok, status: res.status, data: text ? JSON.parse(text) : null }
  }
}

async function signUpOrIn(api, account, inviteToken) {
  const signUp = await api('/api/auth/sign-up/email', { ...account, ...(inviteToken ? { inviteToken } : {}) })
  if (signUp.ok)
    return
  const signIn = await api('/api/auth/sign-in/email', { email: account.email, password: account.password })
  if (!signIn.ok)
    throw new Error(`cannot sign up or in as ${account.email}: HTTP ${signUp.status} ${JSON.stringify(signUp.data)} / ${signIn.status} ${JSON.stringify(signIn.data)}`)
}

const health = await fetch(`${base}/api/health`).then(res => res.text()).catch(() => '')
if (!JSON.parse(health || '{}').ok)
  throw new Error(`API not reachable at ${base}: start it with pnpm dev:design`)

const asAdmin = client()
await signUpOrIn(asAdmin, admin)
const me = await asAdmin('/api/me')
if (me.data?.user?.role !== 'admin')
  throw new Error(`${admin.email} is not an admin on this instance; use a fresh database`)

const feed = await asAdmin('/api/admin/events/feed?limit=1')
if (feed.data?.events?.length) {
  console.log('[seed] feed not empty, nothing to do')
  process.exit(0)
}

const invite = await asAdmin('/api/invites', { email: member.email })
const asMember = client()
await signUpOrIn(asMember, member, invite.data?.token)

const minutesAgo = n => new Date(Date.now() - n * 60_000).toISOString()
const events = [
  ['33199000142', 'blocked', 12],
  ['33199000187', 'blocked', 95],
  ['33639980117', 'allowed', 140],
  ['33261910033', 'blocked', 260],
  ['33199000142', 'blocked', 410],
  ['33465710090', 'screened', 600],
  ['33353010021', 'blocked', 1500],
  ['33536490012', 'screened', 1620],
  ['33639980164', 'allowed', 2900],
  ['33199000101', 'blocked', 3100],
]
for (const [number, action, ago] of events) {
  const res = await asMember('/api/events', { number, prefix: number.slice(0, 5), action, occurredAt: minutesAgo(ago) })
  if (!res.ok)
    throw new Error(`event ${number}: HTTP ${res.status}`)
}
// One event from the admin account, so the feed shows two members.
await asAdmin('/api/events', { number: '33261910077', prefix: '33261', action: 'blocked', occurredAt: minutesAgo(30) })

for (const [pattern, matchType] of [['33199', 'prefix'], ['332619', 'prefix'], ['33199000142', 'exact']]) {
  const res = await asMember('/api/proposals', { pattern, matchType })
  if (!res.ok)
    throw new Error(`proposal ${pattern}: HTTP ${res.status}`)
}

console.log(`[seed] done: admin ${admin.email}, member ${member.email}, ${events.length + 1} events, 3 proposals`)
