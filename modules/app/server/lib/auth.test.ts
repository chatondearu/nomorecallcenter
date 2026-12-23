import { describe, expect, it, vi } from 'vitest'
import { handleAuth } from './auth'

const store = vi.hoisted(() => ({
  user: [] as { email: string, role: string }[],
  session: [],
  account: [],
  verification: [],
}))

// The real Better Auth and hooks over an in-memory database. The lock is an
// in-process queue here; `pnpm auth:acceptance` races the Postgres one.
vi.mock('@better-auth/drizzle-adapter', async () => {
  const { memoryAdapter } = await import('better-auth/adapters/memory')
  return { drizzleAdapter: () => memoryAdapter(store) }
})
vi.mock('@nmcc/db', () => {
  let queue: Promise<unknown> = Promise.resolve()
  return {
    db: {},
    users: {},
    sessions: {},
    accounts: {},
    verifications: {},
    withFirstUserLock: (task: () => Promise<unknown>) => {
      const run = queue.then(task)
      queue = run.catch(() => {})
      return run
    },
  }
})
vi.mock('../utils/invites', () => ({
  countUsers: async () => store.user.length,
  getValidInviteByToken: async () => null,
  consumeInvite: async () => null,
}))

function signUp(email: string) {
  return handleAuth(new Request('http://localhost:3000/api/auth/sign-up/email', {
    method: 'POST',
    headers: { 'content-type': 'application/json', 'origin': 'http://localhost:3000' },
    body: JSON.stringify({ name: 'First', email, password: 'FirstPass123!' }),
  }))
}

describe('handleAuth', () => {
  it('lets one of several simultaneous first sign-ups through, as the only admin', async () => {
    const responses = await Promise.all(['a', 'b', 'c'].map(name => signUp(`${name}@example.com`)))

    expect(responses.map(response => response.status).sort()).toEqual([200, 403, 403])
    expect(store.user.map(user => user.role)).toEqual(['admin'])
  })
})
