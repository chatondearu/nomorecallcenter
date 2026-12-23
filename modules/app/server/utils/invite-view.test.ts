import { describe, expect, it } from 'vitest'
import { inviteEmail, inviteState, inviteUrl } from './invite-view'

describe('invitations', () => {
  const now = new Date('2026-12-23T12:00:00Z')

  it('derives the state from usedAt and expiresAt', () => {
    const later = new Date('2026-12-30T12:00:00Z')
    const earlier = new Date('2026-12-01T12:00:00Z')
    expect(inviteState({ usedAt: null, expiresAt: later }, now)).toBe('pending')
    expect(inviteState({ usedAt: null, expiresAt: earlier }, now)).toBe('expired')
    expect(inviteState({ usedAt: earlier, expiresAt: earlier }, now)).toBe('used')
  })

  it('accepts an address or nothing as recipient', () => {
    expect(inviteEmail(' Lea@Example.com ')).toBe('lea@example.com')
    expect(inviteEmail('  ')).toBeNull()
    expect(inviteEmail(undefined)).toBeNull()
    for (const bad of ['lea', 'lea@', '@example.com', 'a b@c.d', 'a@b@c', 42])
      expect(inviteEmail(bad)).toBeUndefined()
  })

  it('builds the join link', () => {
    expect(inviteUrl('a b', 'https://x.test/')).toBe('https://x.test/rejoindre?invitation=a%20b')
  })
})
