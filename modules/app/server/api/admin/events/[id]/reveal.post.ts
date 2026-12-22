import { callEvents, db, numberReveals } from '@nmcc/db'
import { eq } from 'drizzle-orm'
import { requireAdminSession } from '../../../../utils/auth-session'

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i

/**
 * Instance-admin reveal of one event's clear number (ADR-005 / ADR-010).
 * Every reveal is recorded in the same transaction as the read (ADR-011); if the
 * record cannot be written the transaction rolls back and no number is returned.
 * Rows ingested before the column existed return an empty number.
 */
export default defineEventHandler(async (event) => {
  const session = await requireAdminSession(event)
  const id = getRouterParam(event, 'id')
  if (!id || !UUID_RE.test(id)) {
    throw createError({ statusCode: 400, statusMessage: 'Invalid event id' })
  }

  const number = await db.transaction(async (tx) => {
    const [row] = await tx
      .select({
        callerNumber: callEvents.callerNumber,
        userId: callEvents.userId,
        prefix: callEvents.prefix,
      })
      .from(callEvents)
      .where(eq(callEvents.id, id))
      .limit(1)

    if (!row) {
      throw createError({ statusCode: 404, statusMessage: 'Event not found' })
    }

    await tx.insert(numberReveals).values({
      adminUserId: session.user.id,
      eventId: id,
      memberUserId: row.userId,
      prefix: row.prefix,
    })

    return row.callerNumber ?? ''
  })

  return { number }
})
