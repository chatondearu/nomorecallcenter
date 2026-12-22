import { db, patternKey, proposals } from '@nmcc/db'
import { asc, eq, inArray } from 'drizzle-orm'
import { requireAdminSession } from '../../../utils/auth-session'
import { requireUuid } from '../../../utils/list-evidence'
import { deactivateSharedEntry } from '../../../utils/list-revision'

/**
 * Admin: undo a decision. The proposal goes back to `pending`; an undone approval also
 * removes its shared entry.
 */
export default defineEventHandler(async (event) => {
  await requireAdminSession(event)
  const id = requireUuid(getRouterParam(event, 'id'))

  return db.transaction(async (tx) => {
    const [target] = await tx.select({ pattern: proposals.pattern }).from(proposals).where(eq(proposals.id, id))
    if (!target)
      throw createError({ statusCode: 404, statusMessage: 'Proposal not found' })

    // Lock every proposal of the pattern, in one order: two undos must not both keep the entry.
    const key = patternKey(target.pattern)
    const all = await tx.select({ id: proposals.id, pattern: proposals.pattern }).from(proposals)
    const siblings = await tx
      .select({ id: proposals.id, status: proposals.status })
      .from(proposals)
      .where(inArray(proposals.id, all.filter(row => patternKey(row.pattern) === key).map(row => row.id)))
      .orderBy(asc(proposals.id))
      .for('update')

    const previous = siblings.find(row => row.id === id)?.status
    if (previous === 'pending')
      throw createError({ statusCode: 409, statusMessage: 'Proposal is already pending' })

    await tx
      .update(proposals)
      .set({ status: 'pending', reviewedBy: null, reviewedAt: null, updatedAt: new Date() })
      .where(eq(proposals.id, id))

    const revision = previous === 'approved'
      ? await deactivateSharedEntry(tx, target.pattern)
      : null

    return { proposal: { id, pattern: target.pattern, status: 'pending' }, listRevision: revision }
  })
})
