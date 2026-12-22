import { getValidInviteByToken } from '../../../utils/invites'

/** Public: the invited person has no session. Holding the token is the only right to read it. */
export default defineEventHandler(async (event) => {
  setResponseHeader(event, 'cache-control', 'no-store')

  const token = getRouterParam(event, 'token')
  const invite = token ? await getValidInviteByToken(token) : null
  // One refusal for unknown, used and expired: the caller learns nothing more.
  if (!invite)
    throw createError({ statusCode: 404, statusMessage: 'Invite not found' })

  return { email: invite.email, expiresAt: invite.expiresAt }
})
