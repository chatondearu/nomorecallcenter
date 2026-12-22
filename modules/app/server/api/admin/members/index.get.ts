import { db, users } from '@nmcc/db'
import { asc } from 'drizzle-orm'
import { requireAdminSession } from '../../../utils/auth-session'

/** Admin: the accounts of the instance, oldest first. */
export default defineEventHandler(async (event) => {
  await requireAdminSession(event)

  const members = await db
    .select({ id: users.id, email: users.email, role: users.role, createdAt: users.createdAt })
    .from(users)
    .orderBy(asc(users.createdAt))

  return { members }
})
