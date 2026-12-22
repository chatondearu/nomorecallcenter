import { db, invites } from '@nmcc/db'
import { and, eq, isNull } from 'drizzle-orm'
import { requireAdminSession } from '../../utils/auth-session'
import { requireUuid } from '../../utils/list-evidence'

/** Admin: revoke an unused invitation by deleting it, so its link stops working. */
export default defineEventHandler(async (event) => {
  await requireAdminSession(event)
  const id = requireUuid(getRouterParam(event, 'id'))

  // One statement: an invitation consumed meanwhile is not deleted.
  const [deleted] = await db
    .delete(invites)
    .where(and(eq(invites.id, id), isNull(invites.usedAt)))
    .returning({ id: invites.id })
  if (deleted)
    return { ok: true }

  const [existing] = await db.select({ id: invites.id }).from(invites).where(eq(invites.id, id))
  if (!existing)
    throw createError({ statusCode: 404, statusMessage: 'Invite not found' })
  throw createError({ statusCode: 409, statusMessage: 'Invite already used' })
})
