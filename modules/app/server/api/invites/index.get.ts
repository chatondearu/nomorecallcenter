import { db, invites } from '@nmcc/db'
import { desc } from 'drizzle-orm'
import { requireAdminSession } from '../../utils/auth-session'
import { inviteState, inviteUrl } from '../../utils/invite-view'
import { userEmails } from '../../utils/list-evidence'

/**
 * Admin: every invitation, pending first. The link (which holds the token) is only
 * returned while the invitation can still be used.
 */
export default defineEventHandler(async (event) => {
  await requireAdminSession(event)
  // The body holds live invitation links: no cache may keep it.
  setResponseHeader(event, 'Cache-Control', 'no-store')

  const rows = await db.select().from(invites).orderBy(desc(invites.expiresAt))
  const emails = await userEmails()
  const now = new Date()

  const list = rows.map((row) => {
    const state = inviteState(row, now)
    return {
      id: row.id,
      email: row.email,
      expiresAt: row.expiresAt,
      createdAt: row.createdAt,
      state,
      usedByEmail: row.usedByUserId ? emails.get(row.usedByUserId) ?? null : null,
      url: state === 'pending' ? inviteUrl(row.token) : null,
    }
  })

  return {
    // Stable sort: the expiry order of the query holds inside each group.
    invites: list.sort((a, b) => Number(b.state === 'pending') - Number(a.state === 'pending')),
  }
})
