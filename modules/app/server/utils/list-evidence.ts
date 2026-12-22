import type { CallGroup } from '@nmcc/db'
import { callEvents, db, users } from '@nmcc/db'
import { and, count, eq, gte } from 'drizzle-orm'

const WINDOW_DAYS = 30
const UUID_RE = /^[\da-f]{8}(?:-[\da-f]{4}){3}-[\da-f]{12}$/i

/** Call events of the last 30 days, grouped so that each pattern is matched in memory. */
export async function recentCallGroups(action?: 'blocked'): Promise<CallGroup[]> {
  const since = gte(callEvents.occurredAt, new Date(Date.now() - WINDOW_DAYS * 86_400_000))
  return db
    .select({ prefix: callEvents.prefix, numberHash: callEvents.numberHash, count: count() })
    .from(callEvents)
    .where(action ? and(since, eq(callEvents.action, action)) : since)
    .groupBy(callEvents.prefix, callEvents.numberHash)
}

/** E-mail by user id; the instance holds a handful of accounts. */
export async function userEmails(): Promise<Map<string, string>> {
  const rows = await db.select({ id: users.id, email: users.email }).from(users)
  return new Map(rows.map(row => [row.id, row.email]))
}

/** Route id of a uuid column: anything else is a 400, not a database error. */
export function requireUuid(value: string | undefined): string {
  if (!value || !UUID_RE.test(value))
    throw createError({ statusCode: 400, statusMessage: 'Invalid id' })
  return value
}
