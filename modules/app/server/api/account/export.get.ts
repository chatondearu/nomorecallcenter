import { buildAccountExport } from '../../utils/account'
import { requireAuthSession } from '../../utils/auth-session'
import { purgeExpiredEvents } from '../../utils/events-retention'

/** "Download my data": one JSON file, the signed-in account only. */
export default defineEventHandler(async (event) => {
  const session = await requireAuthSession(event)
  const cutoff = await purgeExpiredEvents()
  setResponseHeader(event, 'cache-control', 'no-store')
  setResponseHeader(event, 'content-disposition', 'attachment; filename="nomorecallcenter-data.json"')

  return buildAccountExport(session.user.id, cutoff)
})
