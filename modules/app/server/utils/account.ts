import type { DeletionMode } from './account-deadline'
import {
  ACCOUNT_DELETION_MODE_KEY,
  callEvents,
  db,
  invites,
  personalRules,
  proposals,
  schemaMeta,
  users,
  verifications,
} from '@nmcc/db'
import { and, asc, eq, gte, isNull, sql } from 'drizzle-orm'
import { deletionMode } from './account-deadline'

type Executor = Pick<typeof db, 'select' | 'update' | 'delete'>

export async function getDeletionMode(): Promise<DeletionMode> {
  const [row] = await db
    .select({ value: schemaMeta.value })
    .from(schemaMeta)
    .where(eq(schemaMeta.key, ACCOUNT_DELETION_MODE_KEY))
  return deletionMode(row?.value)
}

export async function setDeletionMode(mode: DeletionMode) {
  await db
    .insert(schemaMeta)
    .values({ key: ACCOUNT_DELETION_MODE_KEY, value: mode })
    .onConflictDoUpdate({ target: schemaMeta.key, set: { value: mode, updatedAt: new Date() } })
}

export class AdminNotDeletableError extends Error {}

/**
 * What the foreign keys do not do, run before the user row is removed, in both modes. The rest
 * cascades (sessions, accounts, events, rules, proposals) or is set to null (reveals, reviews).
 * Throws for the admin: deleting the only one would reopen `/setup`.
 */
export async function prepareAccountDeletion(userId: string, executor: Executor = db) {
  const [user] = await executor
    .select({ email: users.email, role: users.role })
    .from(users)
    .where(eq(users.id, userId))
  if (!user)
    return
  if (user.role === 'admin')
    throw new AdminNotDeletableError('The instance admin cannot be deleted')

  const email = user.email.toLowerCase()
  // An unused invite for the address is removed: without its e-mail anyone could use it.
  await executor.delete(invites).where(and(isNull(invites.usedAt), sql`lower(${invites.email}) = ${email}`))
  await executor.update(invites).set({ email: null }).where(eq(invites.usedByUserId, userId))
  await executor.update(invites).set({ email: null }).where(sql`lower(${invites.email}) = ${email}`)
  await executor.delete(verifications).where(sql`lower(${verifications.identifier}) = ${email}`)
}

/**
 * The data of one account, and nothing about anyone else. Call history is as members see it:
 * prefix, time and action, never the number or its hash (ADR-010).
 */
export async function buildAccountExport(userId: string, cutoff: Date) {
  const [profile] = await db
    .select({ name: users.name, email: users.email, role: users.role, createdAt: users.createdAt })
    .from(users)
    .where(eq(users.id, userId))

  const rules = await db
    .select({
      pattern: personalRules.pattern,
      matchType: personalRules.matchType,
      effect: personalRules.effect,
      ttlPreset: personalRules.ttlPreset,
      expiresAt: personalRules.expiresAt,
      createdAt: personalRules.createdAt,
    })
    .from(personalRules)
    .where(eq(personalRules.userId, userId))
    .orderBy(asc(personalRules.createdAt))

  const proposed = await db
    .select({
      pattern: proposals.pattern,
      matchType: proposals.matchType,
      status: proposals.status,
      createdAt: proposals.createdAt,
      reviewedAt: proposals.reviewedAt,
    })
    .from(proposals)
    .where(eq(proposals.proposedBy, userId))
    .orderBy(asc(proposals.createdAt))

  const calls = await db
    .select({ prefix: callEvents.prefix, occurredAt: callEvents.occurredAt, action: callEvents.action })
    .from(callEvents)
    .where(and(eq(callEvents.userId, userId), gte(callEvents.occurredAt, cutoff)))
    .orderBy(asc(callEvents.occurredAt))

  return {
    exportedAt: new Date().toISOString(),
    profile: profile ?? null,
    rules: { personal: rules, proposals: proposed },
    calls,
  }
}
