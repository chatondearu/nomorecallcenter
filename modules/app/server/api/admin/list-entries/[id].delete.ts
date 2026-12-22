import { db, listEntries } from '@nmcc/db'
import { eq } from 'drizzle-orm'
import { requireAdminSession } from '../../../utils/auth-session'
import { requireUuid } from '../../../utils/list-evidence'
import { tombstoneSharedEntry } from '../../../utils/list-revision'

/**
 * Admin: remove a proposal entry from the shared list (tombstone, so phones drop it).
 */
export default defineEventHandler(async (event) => {
  await requireAdminSession(event)
  const id = requireUuid(getRouterParam(event, 'id'))

  const revision = await db.transaction(async (tx) => {
    const [entry] = await tx.select({ pattern: listEntries.pattern }).from(listEntries).where(eq(listEntries.id, id))
    if (!entry)
      throw createError({ statusCode: 404, statusMessage: 'List entry not found' })
    return tombstoneSharedEntry(tx, entry.pattern)
  })

  if (revision === null)
    throw createError({ statusCode: 409, statusMessage: 'Not an active proposal entry' })

  return { ok: true, listRevision: revision }
})
