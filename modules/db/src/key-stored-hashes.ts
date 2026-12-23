import { and, eq, isNotNull } from 'drizzle-orm'
import type { PostgresJsDatabase } from 'drizzle-orm/postgres-js'
import { keyNumberHash } from './events.js'
import { callEvents } from './schema/events.js'

/**
 * Keys the unsalted SHA-256 hashes stored before #108. Safe to run again: keyed rows are
 * skipped. Needs NUMBER_HASH_SECRET only when there is a row to rewrite.
 */
export async function keyStoredHashes(db: PostgresJsDatabase): Promise<number> {
  return db.transaction(async (tx) => {
    const rows = await tx
      .select({ id: callEvents.id, numberHash: callEvents.numberHash })
      .from(callEvents)
      .where(and(eq(callEvents.numberHashKeyed, false), isNotNull(callEvents.numberHash)))
      .for('update')
    for (const row of rows) {
      await tx
        .update(callEvents)
        .set({ numberHash: keyNumberHash(row.numberHash!), numberHashKeyed: true })
        .where(eq(callEvents.id, row.id))
    }
    return rows.length
  })
}
