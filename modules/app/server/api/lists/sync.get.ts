import { LISTS_REVISION_KEY, db, listEntries, lists, schemaMeta } from '@nmcc/db'
import { and, eq, exists, getTableColumns, gt, sql } from 'drizzle-orm'
import { requireAuthSession } from '../../utils/auth-session'

/**
 * Authenticated list sync.
 * - since=0 (default): full snapshot of active entries
 * - since>0: entries with revision > since (includes inactive tombstones)
 * An entry is active only when the entry is and its list is enabled (ADR-016).
 */
export default defineEventHandler(async (event) => {
  await requireAuthSession(event)

  const query = getQuery(event)
  const sinceRaw = typeof query.since === 'string' ? query.since : '0'
  const since = Number.parseInt(sinceRaw, 10)
  if (!Number.isFinite(since) || since < 0) {
    throw createError({
      statusCode: 400,
      statusMessage: 'Invalid since (expected non-negative integer)',
    })
  }

  const [meta] = await db
    .select()
    .from(schemaMeta)
    .where(eq(schemaMeta.key, LISTS_REVISION_KEY))
    .limit(1)

  const revision = meta ? Number(meta.value) : 0

  const rows = await db
    .select({ ...getTableColumns(listEntries), enabled: lists.enabled })
    .from(listEntries)
    .innerJoin(lists, eq(lists.slug, listEntries.listSlug))
    .where(since === 0
      ? and(eq(listEntries.active, true), eq(lists.enabled, true))
      : gt(listEntries.revision, since))

  // The lists the server manages, on or off: the phone drops its bundled entries of those.
  const managed = await db
    .select({ slug: lists.slug, name: lists.name, enabled: lists.enabled })
    .from(lists)
    .where(exists(
      db.select({ one: sql`1` }).from(listEntries).where(eq(listEntries.listSlug, lists.slug)),
    ))
    .orderBy(lists.slug)

  return {
    revision,
    since,
    lists: managed,
    entries: rows.map(row => ({
      id: row.id,
      pattern: row.pattern,
      source: row.source,
      attribution: row.attribution,
      sourceDate: row.sourceDate,
      active: row.active && row.enabled,
      revision: row.revision,
    })),
  }
})
