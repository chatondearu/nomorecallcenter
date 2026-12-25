import { db, users } from '@nmcc/db'
import { and, eq, isNull } from 'drizzle-orm'
import { auth } from '../../lib/auth'
import { getDeletionMode } from '../../utils/account'
import { requireAuthSession } from '../../utils/auth-session'

/** `request` mode: the member asks, the admin deletes. The first request date is kept. */
export default defineEventHandler(async (event) => {
  const session = await requireAuthSession(event)
  if ((session.user as { role?: string }).role === 'admin')
    throw createError({ statusCode: 403, statusMessage: 'The instance admin cannot be deleted' })
  if (await getDeletionMode() !== 'request')
    throw createError({ statusCode: 409, statusMessage: 'This instance deletes accounts at once' })

  const body = await readBody<{ password?: unknown }>(event).catch(() => undefined)
  const password = typeof body?.password === 'string' ? body.password : ''
  const valid = password !== '' && await auth.api
    .verifyPassword({ body: { password }, headers: event.headers })
    .then(() => true, () => false)
  if (!valid)
    throw createError({ statusCode: 400, statusMessage: 'Invalid password' })

  await db
    .update(users)
    .set({ deletionRequestedAt: new Date() })
    .where(and(eq(users.id, session.user.id), isNull(users.deletionRequestedAt)))

  return { ok: true }
})
