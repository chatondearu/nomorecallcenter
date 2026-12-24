import { db, listEntries, lists } from '@nmcc/db'
import { and, count, eq } from 'drizzle-orm'
import { requireAdminSession } from '../../../utils/auth-session'
import { userEmails } from '../../../utils/list-evidence'

/** Admin: the named lists, with their provenance, switch and active entry count. */
export default defineEventHandler(async (event) => {
  await requireAdminSession(event)

  const rows = await db
    .select({
      slug: lists.slug,
      name: lists.name,
      licence: lists.licence,
      attribution: lists.attribution,
      sourceDate: lists.sourceDate,
      enabled: lists.enabled,
      entryCount: count(listEntries.id),
    })
    .from(lists)
    .leftJoin(listEntries, and(eq(listEntries.listSlug, lists.slug), eq(listEntries.active, true)))
    .groupBy(lists.slug)
    .orderBy(lists.name)

  return { memberCount: (await userEmails()).size, lists: rows }
})
