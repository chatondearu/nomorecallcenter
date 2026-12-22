import { callEvents, db, numberReveals, retentionCutoff, users } from '@nmcc/db'
import { desc, eq, gte, inArray } from 'drizzle-orm'
import { requireAdminSession } from '../../../utils/auth-session'
import { purgeExpiredEvents, purgeExpiredReveals } from '../../../utils/events-retention'

/**
 * Admin-only near-live poll feed of recent instance events (ADR-006).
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

  const rows = await db
    .select({
      id: callEvents.id,
      prefix: callEvents.prefix,
      numberHash: callEvents.numberHash,
      action: callEvents.action,
      userId: callEvents.userId,
      occurredAt: callEvents.occurredAt,
    })
    .from(callEvents)
    .where(gte(callEvents.occurredAt, cutoff))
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
      occurredAt: r.occurredAt.toISOString(),
      reveal: latest.get(r.id) ?? null,
    })),
  }
})
