import { PROPOSALS_LIST_SLUG, countMatchingCalls, db, isFullNumber, listEntries, patternKey, proposals } from '@nmcc/db'
import { and, eq } from 'drizzle-orm'
import { requireAdminSession } from '../../utils/auth-session'
import { recentCallGroups, userEmails } from '../../utils/list-evidence'
import { PROPOSAL_SOURCE, isListEnabled } from '../../utils/list-revision'

/**
 * Admin: list proposals (default pending), with the evidence a decision needs.
 */
export default defineEventHandler(async (event) => {
  await requireAdminSession(event)

  const query = getQuery(event)
  const statusRaw = typeof query.status === 'string' ? query.status : 'pending'
  if (!['pending', 'approved', 'rejected', 'all'].includes(statusRaw)) {
    throw createError({
      statusCode: 400,
      statusMessage: 'Invalid status (pending|approved|rejected|all)',
    })
  }

  const rows = statusRaw === 'all'
    ? await db.select().from(proposals)
    : await db.select().from(proposals).where(eq(proposals.status, statusRaw))

  const pending = statusRaw === 'pending' || statusRaw === 'all'
    ? rows.filter(row => row.status === 'pending')
    : []
  const proposers = new Map<string, Set<string>>()
  for (const row of pending) {
    const key = patternKey(row.pattern)
    proposers.set(key, (proposers.get(key) ?? new Set()).add(row.proposedBy))
  }

  const calls = pending.length ? await recentCallGroups() : []
  const emails = await userEmails()
  const listed = new Set((await db
    .select({ pattern: listEntries.pattern })
    .from(listEntries)
    .where(and(eq(listEntries.source, PROPOSAL_SOURCE), eq(listEntries.active, true)))
  ).map(entry => patternKey(entry.pattern)))

  return {
    memberCount: emails.size,
    /** False: the proposals list is switched off, so an approval would not block. */
    listEnabled: await isListEnabled(db, PROPOSALS_LIST_SLUG),
    proposals: rows.map((row) => {
      const matching = row.status === 'pending'
        ? countMatchingCalls(row.pattern, row.matchType, calls)
        : null
      return {
        id: row.id,
        pattern: row.pattern,
        matchType: row.matchType,
        fullNumber: isFullNumber(row.pattern, row.matchType),
        status: row.status,
        proposedBy: row.proposedBy,
        proposedByEmail: emails.get(row.proposedBy) ?? null,
        /** Distinct members with a pending proposal for this pattern; null once decided. */
        proposerCount: row.status === 'pending' ? proposers.get(patternKey(row.pattern))?.size ?? 1 : null,
        matchingCalls30d: matching?.count ?? null,
        matchingCallsExact: matching?.exact ?? false,
        /** The pattern is on the shared list right now, from a proposal. */
        listed: listed.has(patternKey(row.pattern)),
        personalRuleId: row.personalRuleId,
        reviewedBy: row.reviewedBy,
        reviewedByEmail: row.reviewedBy ? emails.get(row.reviewedBy) ?? null : null,
        reviewedAt: row.reviewedAt ? row.reviewedAt.toISOString() : null,
        createdAt: row.createdAt.toISOString(),
        updatedAt: row.updatedAt.toISOString(),
      }
    }),
  }
})
