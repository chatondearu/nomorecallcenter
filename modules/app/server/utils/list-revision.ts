import { LISTS_REVISION_KEY, db, listEntries, proposals, schemaMeta } from '@nmcc/db'
import { and, eq, gte, sql } from 'drizzle-orm'

export const PROPOSAL_SOURCE = 'proposal'
const PROPOSAL_ATTRIBUTION = 'Member proposal approved by instance admin (ADR-001).'

export type Transaction = Parameters<Parameters<typeof db.transaction>[0]>[0]

async function bumpRevision(tx: Transaction, now: Date): Promise<number> {
  const [meta] = await tx
    .insert(schemaMeta)
    .values({ key: LISTS_REVISION_KEY, value: '1', updatedAt: now })
    .onConflictDoUpdate({
      target: schemaMeta.key,
      set: { value: sql`(${schemaMeta.value}::bigint + 1)::text`, updatedAt: now },
    })
    .returning({ value: schemaMeta.value })
  return Number(meta!.value)
}

/**
 * Upsert a shared list entry from an approved proposal and bump sync revision.
 * Returns the new revision.
 */
export async function applyProposalToSharedList(pattern: string): Promise<number> {
  const now = new Date()
  const sourceDate = now.toISOString().slice(0, 10)

  return db.transaction(async (tx) => {
    const revision = await bumpRevision(tx, now)

    await tx
      .insert(listEntries)
      .values({
        pattern,
        source: PROPOSAL_SOURCE,
        attribution: PROPOSAL_ATTRIBUTION,
        sourceDate,
        active: true,
        revision,
        createdAt: now,
        updatedAt: now,
      })
      .onConflictDoUpdate({
        target: listEntries.pattern,
        set: {
          source: PROPOSAL_SOURCE,
          attribution: PROPOSAL_ATTRIBUTION,
          sourceDate,
          active: true,
          revision,
          // `createdAt` is when the entry last entered the list from a proposal: approvals
          // older than it no longer justify it (see `deactivateSharedEntry`).
          createdAt: sql`case when ${listEntries.active} and ${listEntries.source} = ${PROPOSAL_SOURCE} then ${listEntries.createdAt} else excluded.created_at end`,
          updatedAt: now,
        },
      })

    return revision
  })
}

/**
 * Tombstone the proposal entry of a pattern and bump the revision, so phones drop it.
 * Returns the new revision, or null when there was no active proposal entry.
 */
export async function tombstoneSharedEntry(tx: Transaction, pattern: string): Promise<number | null> {
  const now = new Date()
  const owned = and(
    eq(listEntries.pattern, pattern),
    eq(listEntries.source, PROPOSAL_SOURCE),
    eq(listEntries.active, true),
  )
  const [entry] = await tx.select({ id: listEntries.id }).from(listEntries).where(owned).for('update')
  if (!entry)
    return null

  const revision = await bumpRevision(tx, now)
  await tx.update(listEntries).set({ active: false, revision, updatedAt: now }).where(owned)
  return revision
}

/**
 * After an approval is undone: remove the entry unless another approved proposal of the same
 * pattern still justifies it. The caller has already moved the undone proposal to `pending`.
 */
export async function deactivateSharedEntry(tx: Transaction, pattern: string): Promise<number | null> {
  const [entry] = await tx
    .select({ createdAt: listEntries.createdAt })
    .from(listEntries)
    .where(eq(listEntries.pattern, pattern))
  if (!entry)
    return null

  const [other] = await tx
    .select({ id: proposals.id })
    .from(proposals)
    .where(and(
      eq(proposals.pattern, pattern),
      eq(proposals.status, 'approved'),
      gte(proposals.reviewedAt, entry.createdAt),
    ))
    .limit(1)

  return other ? null : tombstoneSharedEntry(tx, pattern)
}
