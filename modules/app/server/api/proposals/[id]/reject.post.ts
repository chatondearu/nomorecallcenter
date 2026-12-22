import { db, proposals } from '@nmcc/db'
import { and, eq } from 'drizzle-orm'
import { requireAdminSession } from '../../../utils/auth-session'

export default defineEventHandler(async (event) => {
  const session = await requireAdminSession(event)
  const id = getRouterParam(event, 'id')
  if (!id) {
    throw createError({ statusCode: 400, statusMessage: 'Missing proposal id' })
  }

  const [existing] = await db
    .select()
    .from(proposals)
    .where(eq(proposals.id, id))
    .limit(1)

  if (!existing) {
    throw createError({ statusCode: 404, statusMessage: 'Proposal not found' })
  }

  if (existing.status !== 'pending') {
    throw createError({
      statusCode: 409,
      statusMessage: `Proposal is already ${existing.status}`,
    })
  }

  const now = new Date()
  const [row] = await db
    .update(proposals)
    .set({
      status: 'rejected',
      reviewedBy: session.user.id,
      reviewedAt: now,
      updatedAt: now,
    })
    // Still pending at write time: a concurrent approval must not be overwritten.
    .where(and(eq(proposals.id, id), eq(proposals.status, 'pending')))
    .returning()

  if (!row) {
    throw createError({ statusCode: 409, statusMessage: 'Proposal is no longer pending' })
  }

  return {
    proposal: {
      id: row.id,
      pattern: row.pattern,
      matchType: row.matchType,
      status: row.status,
      reviewedBy: row.reviewedBy,
      reviewedAt: row.reviewedAt?.toISOString() ?? null,
    },
  }
})
