import crypto from 'node:crypto'
import process from 'node:process'
import { drizzleAdapter } from '@better-auth/drizzle-adapter'
import { accounts, db, sessions, users, verifications, withFirstUserLock } from '@nmcc/db'
import { betterAuth } from 'better-auth'
import { APIError, createAuthMiddleware } from 'better-auth/api'
import { AdminNotDeletableError, getDeletionMode, prepareAccountDeletion } from '../utils/account'
import { consumeInvite, countUsers, getValidInviteByToken } from '../utils/invites'

const betterAuthUrl = process.env.BETTER_AUTH_URL || 'http://localhost:3000'
const betterAuthSecret = process.env.BETTER_AUTH_SECRET || 'dev-only-better-auth-secret'
const bootstrapAdminEmail = process.env.BOOTSTRAP_ADMIN_EMAIL?.trim().toLowerCase() || ''
// The admin setup page matches this text (setup-errors.ts).
const RESERVED_ADDRESS = 'Only the bootstrap admin email may register on an empty instance'

const trustedOrigins = Array.from(new Set([
  betterAuthUrl,
  process.env.NUXT_PUBLIC_BASE_URL?.replace(/\/$/, ''),
  process.env.ADMIN_URL?.replace(/\/$/, ''),
  'http://localhost:3000',
  'http://127.0.0.1:3000',
  'http://localhost:3001',
  'http://127.0.0.1:3001',
].filter((value): value is string => Boolean(value))))

function normalizeEmail(email: unknown): string {
  return typeof email === 'string' ? email.trim().toLowerCase() : ''
}

export const auth = betterAuth({
  baseURL: betterAuthUrl,
  secret: betterAuthSecret,
  emailAndPassword: {
    enabled: true,
    disableSignUp: false,
  },
  user: {
    // Self-service deletion, `immediate` mode only: see the `/delete-user` check below.
    deleteUser: {
      enabled: true,
      beforeDelete: async (user) => {
        try {
          await prepareAccountDeletion(user.id)
        }
        catch (error) {
          if (error instanceof AdminNotDeletableError)
            throw new APIError('FORBIDDEN', { message: error.message })
          throw error
        }
      },
    },
    additionalFields: {
      role: {
        type: 'string',
        required: true,
        defaultValue: 'user',
        input: false,
      },
    },
  },
  database: drizzleAdapter(db, {
    provider: 'pg',
    usePlural: true,
    schema: {
      users,
      sessions,
      accounts,
      verifications,
    },
  }),
  databaseHooks: {
    user: {
      create: {
        before: async (user) => {
          const existing = await countUsers()
          const email = normalizeEmail(user.email)

          if (existing === 0) {
            if (bootstrapAdminEmail && email !== bootstrapAdminEmail) {
              throw new APIError('FORBIDDEN', { message: RESERVED_ADDRESS })
            }
            return { data: { ...user, role: 'admin' } }
          }

          return { data: { ...user, role: 'user' } }
        },
      },
    },
  },
  hooks: {
    before: createAuthMiddleware(async (ctx) => {
      // Without this the endpoint skips the request mode, and Better Auth accepts a session
      // younger than `freshAge` with no password. The callback route is never used.
      if (ctx.path?.startsWith('/delete-user')) {
        const password = (ctx.body as { password?: unknown } | undefined)?.password
        if (ctx.path !== '/delete-user' || typeof password !== 'string' || !password)
          throw new APIError('FORBIDDEN', { message: 'Password required to delete the account' })
        if (await getDeletionMode() !== 'immediate')
          throw new APIError('FORBIDDEN', { message: 'This instance processes deletion requests: ask for one' })
        return
      }

      if (ctx.path !== '/sign-up/email')
        return

      const body = ctx.body as { email?: string, inviteToken?: string } | undefined
      const email = normalizeEmail(body?.email)
      const existing = await countUsers()

      if (existing === 0) {
        if (bootstrapAdminEmail && email !== bootstrapAdminEmail) {
          throw new APIError('FORBIDDEN', { message: RESERVED_ADDRESS })
        }
        return
      }

      const inviteToken = typeof body?.inviteToken === 'string' ? body.inviteToken.trim() : ''
      if (!inviteToken) {
        throw new APIError('FORBIDDEN', {
          message: 'Public sign-up is disabled. Use a valid invite token.',
        })
      }

      const invite = await getValidInviteByToken(inviteToken)
      if (!invite) {
        throw new APIError('FORBIDDEN', {
          message: 'Invite not found, used, or expired',
        })
      }

      if (invite.email && normalizeEmail(invite.email) !== email) {
        throw new APIError('FORBIDDEN', {
          message: 'Invite email does not match registration email',
        })
      }
    }),
    after: createAuthMiddleware(async (ctx) => {
      if (ctx.path !== '/sign-up/email')
        return

      const body = ctx.body as { inviteToken?: string } | undefined
      const inviteToken = typeof body?.inviteToken === 'string' ? body.inviteToken.trim() : ''
      const newSession = ctx.context.newSession
      const userId = newSession?.user?.id
      if (!inviteToken || !userId)
        return

      await consumeInvite(inviteToken, userId)
    }),
  },
  advanced: {
    database: {
      generateId: () => crypto.randomUUID(),
    },
  },
  trustedOrigins,
})

/**
 * Entry point of the auth routes. While the instance has no account, writes run
 * one at a time: the hooks above count the accounts, so two first sign-ups must
 * not overlap. No path matching, so no spelling of the sign-up URL skips it.
 */
export async function handleAuth(request: Request): Promise<Response> {
  if (request.method !== 'POST' || await countUsers() > 0)
    return auth.handler(request)

  // Read the body first: a stalled upload must not hold the lock.
  const buffered = new Request(request, { body: await request.arrayBuffer() })
  return withFirstUserLock(() => auth.handler(buffered))
}
