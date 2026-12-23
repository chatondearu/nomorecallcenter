import { countUsers } from '../utils/invites'

/** Public: tells the admin whether the instance has no account yet. One boolean, nothing else. */
export default defineEventHandler(async (event) => {
  setResponseHeader(event, 'cache-control', 'no-store')

  return { needsSetup: await countUsers() === 0 }
})
