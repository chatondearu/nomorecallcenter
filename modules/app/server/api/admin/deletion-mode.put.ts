import { setDeletionMode } from '../../utils/account'
import { requireAdminSession } from '../../utils/auth-session'

/** Admin: how members of this instance delete their account. */
export default defineEventHandler(async (event) => {
  await requireAdminSession(event)
  const body = await readBody<{ mode?: unknown }>(event).catch(() => undefined)
  const mode = body?.mode
  if (mode !== 'request' && mode !== 'immediate')
    throw createError({ statusCode: 400, statusMessage: 'Invalid mode (request|immediate)' })

  await setDeletionMode(mode)
  return { mode }
})
