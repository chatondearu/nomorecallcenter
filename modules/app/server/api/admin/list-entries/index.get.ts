import { PROPOSALS_LIST_SLUG, countMatchingCalls, db, isFullNumber, listEntries, patternKey, proposals } from '@nmcc/db'
import { and, desc, eq } from 'drizzle-orm'
import { requireAdminSession } from '../../../utils/auth-session'
import { recentCallGroups, userEmails } from '../../../utils/list-evidence'
import { PROPOSAL_SOURCE, isListEnabled } from '../../../utils/list-revision'

/**
 * Admin: active shared entries that came from proposals. The ARCEP entries are not listed.
 */
export default defineEventHandler(async (event) => {
  await requireAdminSession(event)

  const active = await db
    .select()
    .from(listEntries)
    .where(and(eq(listEntries.source, PROPOSAL_SOURCE), eq(listEntries.active, true)))
    .orderBy(desc(listEntries.createdAt))
  // Two spellings of one pattern are one row; removing it tombstones both.
  const entries = [...new Map(active.map(entry => [patternKey(entry.pattern), entry])).values()]

  // An entry has no link to its proposal: the latest approval of the same pattern is it.
  const approved = await db
    .select()
    .from(proposals)
    .where(eq(proposals.status, 'approved'))
    .orderBy(desc(proposals.reviewedAt))
  const latest = new Map<string, typeof proposals.$inferSelect>()
  for (const row of approved) {
    const key = patternKey(row.pattern)
    if (!latest.has(key))
      latest.set(key, row)
  }

  const calls = entries.length ? await recentCallGroups('blocked') : []
  const emails = await userEmails()

  return {
    memberCount: emails.size,
    listEnabled: await isListEnabled(db, PROPOSALS_LIST_SLUG),
    entries: entries.map((entry) => {
      const proposal = latest.get(patternKey(entry.pattern))
      const matchType = proposal?.matchType ?? 'prefix'
      const blocked = countMatchingCalls(entry.pattern, matchType, calls)
      return {
        id: entry.id,
        pattern: entry.pattern,
        matchType,
        fullNumber: isFullNumber(entry.pattern, matchType),
        addedAt: entry.createdAt.toISOString(),
        approvedByEmail: proposal?.reviewedBy ? emails.get(proposal.reviewedBy) ?? null : null,
        proposedByEmail: proposal ? emails.get(proposal.proposedBy) ?? null : null,
        blockedCalls30d: blocked.count,
        blockedCallsExact: blocked.exact,
      }
    }),
  }
})
