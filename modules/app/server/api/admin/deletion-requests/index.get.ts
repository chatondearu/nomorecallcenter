import { db, users } from '@nmcc/db'
import { asc, isNotNull } from 'drizzle-orm'
import { getDeletionMode } from '../../../utils/account'
import { deletionDeadline } from '../../../utils/account-deadline'
import { requireAdminSession } from '../../../utils/auth-session'

/** Admin: the mode and the pending requests, oldest first. A mode change keeps them. */
export default defineEventHandler(async (event) => {
  await requireAdminSession(event)

  const rows = await db
    .select({ id: users.id, email: users.email, requestedAt: users.deletionRequestedAt })
    .from(users)
    .where(isNotNull(users.deletionRequestedAt))
    .orderBy(asc(users.deletionRequestedAt))

  return {
    mode: await getDeletionMode(),
    requests: rows.map(row => ({
      id: row.id,
      email: row.email,
      requestedAt: row.requestedAt!.toISOString(),
      deadline: deletionDeadline(row.requestedAt!).toISOString(),
    })),
  }
})
