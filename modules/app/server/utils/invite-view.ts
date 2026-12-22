/** Pure invitation helpers: no database import, so they can be unit-tested. */
import process from 'node:process'

export type InviteState = 'pending' | 'used' | 'expired'

export function inviteState(invite: { usedAt: Date | null, expiresAt: Date }, now: Date = new Date()): InviteState {
  if (invite.usedAt)
    return 'used'
  return invite.expiresAt > now ? 'pending' : 'expired'
}

/** Link to the `/rejoindre` page, on the public origin of the instance. */
export function inviteUrl(token: string, baseUrl: string = process.env.BETTER_AUTH_URL || 'http://localhost:3000'): string {
  return `${baseUrl.replace(/\/$/, '')}/rejoindre?invitation=${encodeURIComponent(token)}`
}
