import { beforeEach, describe, expect, it, vi } from 'vitest'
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
const account = vi.hoisted(() => ({ mode: 'request' }))
vi.mock('../utils/account', () => {
  class AdminNotDeletableError extends Error {}
  return {
    AdminNotDeletableError,
    getDeletionMode: async () => account.mode,
    prepareAccountDeletion: async (id: string) => {
      if (store.user.find(user => (user as { id?: string }).id === id)?.role === 'admin')
        throw new AdminNotDeletableError('The instance admin cannot be deleted')
    },
  }
})
vi.mock('../utils/invites', () => ({
  countUsers: async () => store.user.length,
  getValidInviteByToken: async () => null,
  consumeInvite: async () => null,
}))

function post(body: string | ReadableStream) {
  return handleAuth(new Request('http://localhost:3000/api/auth/sign-up/email', {
    method: 'POST',
    headers: { 'content-type': 'application/json', 'origin': 'http://localhost:3000' },
    body,
    duplex: 'half',
  } as RequestInit))
}

function signUp(email: string) {
  return post(JSON.stringify({ name: 'First', email, password: 'FirstPass123!' }))
}

describe('handleAuth', () => {
  beforeEach(() => {
    store.user.length = 0
  })

  it('does not hold the lock while a request body is still arriving', async () => {
    void post(new ReadableStream()) // never closes

    expect((await signUp('fast@example.com')).status).toBe(200)
  })

  it('lets one of several simultaneous first sign-ups through, as the only admin', async () => {
    const responses = await Promise.all(['a', 'b', 'c'].map(name => signUp(`${name}@example.com`)))

    expect(responses.map(response => response.status).sort()).toEqual([200, 403, 403])
    expect(store.user.map(user => user.role)).toEqual(['admin'])
  })
})

describe('/delete-user', () => {
  beforeEach(() => {
    store.user.length = 0
    account.mode = 'request'
  })

  /** A signed-in account, and its deletion attempts. */
  async function signedIn(role: 'admin' | 'user') {
    const created = await signUp(`${role}-${Math.random()}@example.com`)
    Object.assign(store.user[0]!, { role })
    const cookie = created.headers.getSetCookie().map(value => value.split(';')[0]).join('; ')
    return (body: object) => handleAuth(new Request('http://localhost:3000/api/auth/delete-user', {
      method: 'POST',
      headers: { 'content-type': 'application/json', 'origin': 'http://localhost:3000', cookie },
      body: JSON.stringify(body),
    }))
  }

  it('is refused in request mode, and in immediate mode without the password', async () => {
    const remove = await signedIn('user')
    expect((await remove({ password: 'FirstPass123!' })).status).toBe(403)

    account.mode = 'immediate'
    // A fresh session: Better Auth alone would accept this.
    expect((await remove({})).status).toBe(403)
    expect((await remove({ password: 'wrong-password' })).status).toBe(400)
    expect(store.user).toHaveLength(1)

    expect((await remove({ password: 'FirstPass123!' })).status).toBe(200)
    expect(store.user).toHaveLength(0)
  })

  it('never deletes the admin', async () => {
    account.mode = 'immediate'
    const remove = await signedIn('admin')
    expect((await remove({ password: 'FirstPass123!' })).status).toBe(403)
    expect(store.user).toHaveLength(1)
  })
})
