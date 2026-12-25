import { db, users } from '@nmcc/db'
import { and, eq, isNotNull, ne } from 'drizzle-orm'
import { prepareAccountDeletion } from '../../../utils/account'
import { requireAdminSession } from '../../../utils/auth-session'

const UUID = /^[\da-f]{8}-[\da-f]{4}-[\da-f]{4}-[\da-f]{4}-[\da-f]{12}$/i

/** Admin: deletes an account that asked for it, and only such an account. */
export default defineEventHandler(async (event) => {
  await requireAdminSession(event)
  const id = getRouterParam(event, 'id') ?? ''

  await db.transaction(async (tx) => {
    const [pending] = UUID.test(id)
      ? await tx
          .select({ id: users.id })
          .from(users)
          .where(and(eq(users.id, id), isNotNull(users.deletionRequestedAt), ne(users.role, 'admin')))
          .for('update')
      : []
    if (!pending)
      throw createError({ statusCode: 404, statusMessage: 'No pending deletion request for this account' })

    await prepareAccountDeletion(pending.id, tx)
    await tx.delete(users).where(eq(users.id, pending.id))
  })

  return { ok: true }
})
