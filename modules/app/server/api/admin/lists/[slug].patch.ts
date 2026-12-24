import { db } from '@nmcc/db'
import { requireAdminSession } from '../../../utils/auth-session'
import { setListEnabled } from '../../../utils/list-revision'

/** Admin: switch a named list on or off for everyone (ADR-016). */
export default defineEventHandler(async (event) => {
  await requireAdminSession(event)
  const slug = getRouterParam(event, 'slug') ?? ''
  const body = await readBody<{ enabled?: unknown }>(event)
  const enabled = body?.enabled
  if (typeof enabled !== 'boolean')
    throw createError({ statusCode: 400, statusMessage: 'Invalid enabled (expected a boolean)' })

  const revision = await db.transaction(tx => setListEnabled(tx, slug, enabled))
  if (revision === undefined)
    throw createError({ statusCode: 404, statusMessage: 'List not found' })

  // `listRevision` is null when the list already had that value.
  return { ok: true, enabled, listRevision: revision }
})
