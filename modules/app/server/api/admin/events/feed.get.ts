import { callEvents, db, isEventAction, numberReveals, retentionCutoff, users } from '@nmcc/db'
import { and, desc, eq, gte, inArray } from 'drizzle-orm'
import { requireAdminSession } from '../../../utils/auth-session'
import { purgeExpiredEvents, purgeExpiredReveals } from '../../../utils/events-retention'

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i

/**
 * Admin-only near-live poll feed of recent instance events (ADR-006).
 * Optional filters: `action`, `userId`.
 */
export default defineEventHandler(async (event) => {
  await requireAdminSession(event)
  const now = new Date()
  await purgeExpiredEvents(now)
  await purgeExpiredReveals(now)
  const cutoff = retentionCutoff(now)

  const query = getQuery(event)
  const limitRaw = Number(query.limit ?? 50)
  const limit = Number.isFinite(limitRaw)
    ? Math.min(Math.max(Math.floor(limitRaw), 1), 200)
    : 50

  const { action, userId } = query
  if (action !== undefined && !isEventAction(action))
    throw createError({ statusCode: 400, statusMessage: 'Invalid action' })
  if (userId !== undefined && (typeof userId !== 'string' || !UUID_RE.test(userId)))
    throw createError({ statusCode: 400, statusMessage: 'Invalid userId' })

  const rows = await db
    .select({
      id: callEvents.id,
      prefix: callEvents.prefix,
      numberHash: callEvents.numberHash,
      action: callEvents.action,
      userId: callEvents.userId,
      memberEmail: users.email,
      occurredAt: callEvents.occurredAt,
    })
    .from(callEvents)
    .innerJoin(users, eq(users.id, callEvents.userId))
    .where(and(
      gte(callEvents.occurredAt, cutoff),
      action ? eq(callEvents.action, action) : undefined,
      userId ? eq(callEvents.userId, userId) : undefined,
    ))
    .orderBy(desc(callEvents.occurredAt))
    .limit(limit)

  // Latest reveal per event (ADR-011); rows come newest first, so the first one seen wins.
  const reveals = rows.length
    ? await db
        .select({ eventId: numberReveals.eventId, at: numberReveals.revealedAt, by: users.email })
        .from(numberReveals)
        .leftJoin(users, eq(users.id, numberReveals.adminUserId))
        .where(inArray(numberReveals.eventId, rows.map(r => r.id)))
        .orderBy(desc(numberReveals.revealedAt))
    : []
  const latest = new Map<string, { at: string, by: string | null }>()
  for (const r of reveals) {
    if (!latest.has(r.eventId))
      latest.set(r.eventId, { at: r.at.toISOString(), by: r.by })
  }

  return {
    retentionCutoff: cutoff.toISOString(),
    events: rows.map(r => ({
      id: r.id,
      prefix: r.prefix,
      hash: r.numberHash,
      action: r.action,
      userId: r.userId,
      memberEmail: r.memberEmail,
      occurredAt: r.occurredAt.toISOString(),
      reveal: latest.get(r.id) ?? null,
    })),
  }
})
