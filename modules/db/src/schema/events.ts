import { boolean, index, pgTable, text, timestamp, uuid } from 'drizzle-orm/pg-core'
import { users } from './auth'

/**
 * Call screening events (ADR-010).
 * callerNumber is the clear normalized number. Reads expose numberHash (keyed, hex) unless an admin reveals one event.
 */
export const callEvents = pgTable('call_events', {
  id: uuid('id').primaryKey().defaultRandom(),
  userId: uuid('user_id').notNull().references(() => users.id, { onDelete: 'cascade' }),
  /** Digits-only prefix (2–8); null when hash-only */
  prefix: text('prefix'),
  /** Keyed hash of the normalized digits (`hashCallerNumber`) */
  numberHash: text('number_hash'),
  /** False on a hash stored before #108: `drizzle:migrate` keys it. */
  numberHashKeyed: boolean('number_hash_keyed').notNull().default(false),
  /** Clear normalized digits; null on rows ingested before ADR-010 */
  callerNumber: text('caller_number'),
  /** screened | blocked | allowed */
  action: text('action').notNull(),
  occurredAt: timestamp('occurred_at', { withTimezone: true, mode: 'date' }).notNull(),
  createdAt: timestamp('created_at', { withTimezone: true, mode: 'date' }).defaultNow().notNull(),
}, table => [
  index('call_events_user_occurred_idx').on(table.userId, table.occurredAt),
  index('call_events_occurred_idx').on(table.occurredAt),
])
