import type { db } from '@nmcc/db'
import { LISTS_REVISION_KEY, listEntries, patternKey, proposals, schemaMeta } from '@nmcc/db'
import { and, eq, inArray, sql } from 'drizzle-orm'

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
export async function applyProposalToSharedList(tx: Transaction, pattern: string): Promise<number> {
  const now = new Date()
  const sourceDate = now.toISOString().slice(0, 10)
  // The revision row is always locked before any entry, so list writers cannot deadlock.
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
}

/** Active proposal entries for any spelling of the pattern, locked for the transaction. */
async function lockProposalEntries(tx: Transaction, pattern: string) {
  await tx.select().from(schemaMeta).where(eq(schemaMeta.key, LISTS_REVISION_KEY)).for('update')
  const key = patternKey(pattern)
  const active = await tx
    .select({ id: listEntries.id, pattern: listEntries.pattern, createdAt: listEntries.createdAt })
    .from(listEntries)
    .where(and(eq(listEntries.source, PROPOSAL_SOURCE), eq(listEntries.active, true)))
    .for('update')
  return active.filter(entry => patternKey(entry.pattern) === key)
}

/**
 * Tombstone every proposal entry of a pattern and bump the revision, so phones drop it.
 * Returns the new revision, or null when there was no active proposal entry.
 */
export async function tombstoneSharedEntry(tx: Transaction, pattern: string): Promise<number | null> {
  const entries = await lockProposalEntries(tx, pattern)
  if (!entries.length)
    return null

  const now = new Date()
  const revision = await bumpRevision(tx, now)
  await tx
    .update(listEntries)
    .set({ active: false, revision, updatedAt: now })
    .where(inArray(listEntries.id, entries.map(entry => entry.id)))
  return revision
}

/**
 * After an approval is undone: remove the entries unless another approved proposal of the same
 * pattern still justifies them. The caller has already moved the undone proposal to `pending`.
 */
export async function deactivateSharedEntry(tx: Transaction, pattern: string): Promise<number | null> {
  const entries = await lockProposalEntries(tx, pattern)
  if (!entries.length)
    return null

  const since = Math.min(...entries.map(entry => entry.createdAt.getTime()))
  const key = patternKey(pattern)
  const approved = await tx
    .select({ pattern: proposals.pattern, reviewedAt: proposals.reviewedAt })
    .from(proposals)
    .where(eq(proposals.status, 'approved'))
  const held = approved.some(row =>
    patternKey(row.pattern) === key && row.reviewedAt !== null && row.reviewedAt.getTime() >= since)

  return held ? null : tombstoneSharedEntry(tx, pattern)
}
