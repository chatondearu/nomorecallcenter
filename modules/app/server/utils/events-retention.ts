import { callEvents, db, numberReveals, retentionCutoff, revealsRetentionCutoff } from '@nmcc/db'
import { lt } from 'drizzle-orm'

/** Lazy purge of events older than the configured retention window (clear number included). */
export async function purgeExpiredEvents(now: Date = new Date()) {
  const cutoff = retentionCutoff(now)
  await db.delete(callEvents).where(lt(callEvents.occurredAt, cutoff))
  return cutoff
}

/** Lazy purge of reveal records older than 12 months (ADR-011). */
export async function purgeExpiredReveals(now: Date = new Date()) {
  await db.delete(numberReveals).where(lt(numberReveals.revealedAt, revealsRetentionCutoff(now)))
}
