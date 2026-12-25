import { db, users } from '@nmcc/db'
import { eq } from 'drizzle-orm'
import { getDeletionMode } from '../../utils/account'
import { deletionDeadline } from '../../utils/account-deadline'
import { requireAuthSession } from '../../utils/auth-session'

/** The signed-in account, as `/compte` shows it. */
export default defineEventHandler(async (event) => {
  const session = await requireAuthSession(event)
  setResponseHeader(event, 'cache-control', 'no-store')

  const [user] = await db
    .select({ email: users.email, role: users.role, requestedAt: users.deletionRequestedAt })
    .from(users)
    .where(eq(users.id, session.user.id))
  if (!user)
    throw createError({ statusCode: 401, statusMessage: 'Unauthorized' })

  return {
    email: user.email,
    role: user.role,
    deletionMode: await getDeletionMode(),
    deletionRequestedAt: user.requestedAt?.toISOString() ?? null,
    deletionDeadline: user.requestedAt ? deletionDeadline(user.requestedAt).toISOString() : null,
  }
})
