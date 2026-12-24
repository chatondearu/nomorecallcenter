import process from 'node:process'
import { and, eq, notInArray, sql } from 'drizzle-orm'
import { drizzle } from 'drizzle-orm/postgres-js'
import postgres from 'postgres'
import { ARCEP_SOURCE_ID, loadArcepLists } from './arcep-lists.js'
import { LISTS_REVISION_KEY, listEntries, lists, schemaMeta } from './schema/index.js'

function requireDatabaseUrl(): string {
  const url = process.env.DATABASE_URL
  if (!url) {
    console.error('[lists:seed] DATABASE_URL is not set')
    process.exit(1)
  }
  return url
}

async function main() {
  const sqlClient = postgres(requireDatabaseUrl(), { max: 1, prepare: false })
  const db = drizzle(sqlClient)
  const source = loadArcepLists()

  try {
    // One transaction: a sync must not read the new revision before its entries.
    await db.transaction(async (tx) => {
      const now = new Date()
      const [meta] = await tx
        .insert(schemaMeta)
        .values({ key: LISTS_REVISION_KEY, value: '1', updatedAt: now })
        .onConflictDoUpdate({
          target: schemaMeta.key,
          set: { value: sql`(${schemaMeta.value}::bigint + 1)::text`, updatedAt: now },
        })
        .returning({ value: schemaMeta.value })
      const revision = Number(meta!.value)

      for (const list of source.lists) {
        const { slug, name, licence, attribution, sourceDate } = list
        // `enabled` is the admin's choice: a new list is on by default, a seed never writes it.
        await tx
          .insert(lists)
          .values({ slug, name, licence, attribution, sourceDate })
          .onConflictDoUpdate({ target: lists.slug, set: { name, licence, attribution, sourceDate, updatedAt: now } })

        for (const pattern of list.prefixes) {
          const values = { source: ARCEP_SOURCE_ID, attribution, sourceDate, active: true, revision, updatedAt: now }
          await tx
            .insert(listEntries)
            .values({ listSlug: slug, pattern, ...values })
            .onConflictDoUpdate({ target: [listEntries.listSlug, listEntries.pattern], set: values })
        }

        const tombstoned = await tx
          .update(listEntries)
          .set({ active: false, revision, updatedAt: now })
          .where(and(
            eq(listEntries.listSlug, slug),
            eq(listEntries.active, true),
            notInArray(listEntries.pattern, list.prefixes),
          ))
          .returning({ pattern: listEntries.pattern })

        console.log(`[lists:seed] ${slug}: active=${list.prefixes.length} tombstoned=${tombstoned.length}`)
      }
      console.log(`[lists:seed] revision=${revision}`)
    })
  }
  finally {
    await sqlClient.end()
  }
}

main().catch((error) => {
  console.error('[lists:seed] failed', error)
  process.exit(1)
})
