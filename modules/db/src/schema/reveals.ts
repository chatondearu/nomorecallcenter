import { index, pgTable, text, timestamp, uuid } from 'drizzle-orm/pg-core'
import { users } from './auth'

/**
 * One row per admin number reveal (ADR-011). Never holds the clear number or a hash.
 * eventId has no foreign key: the event is purged at 90 days, the record stays 12 months.
 * User ids are set null on delete so the trace survives the account.
 */
export const numberReveals = pgTable('number_reveals', {
  id: uuid('id').primaryKey().defaultRandom(),
  adminUserId: uuid('admin_user_id').references(() => users.id, { onDelete: 'set null' }),
  eventId: uuid('event_id').notNull(),
  memberUserId: uuid('member_user_id').references(() => users.id, { onDelete: 'set null' }),
  prefix: text('prefix'),
  revealedAt: timestamp('revealed_at', { withTimezone: true, mode: 'date' }).defaultNow().notNull(),
}, table => [
  index('number_reveals_event_idx').on(table.eventId),
  index('number_reveals_revealed_idx').on(table.revealedAt),
])
