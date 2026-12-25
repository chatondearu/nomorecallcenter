import { describe, expect, it } from 'vitest'
import { deletionDeadline, deletionMode } from './account-deadline'

describe('deletionDeadline', () => {
  it('is one calendar month later, clamped to the end of a shorter month', () => {
    expect(deletionDeadline(new Date('2026-03-15T10:00:00Z')).toISOString()).toBe('2026-04-15T10:00:00.000Z')
    expect(deletionDeadline(new Date('2027-01-31T10:00:00Z')).toISOString()).toBe('2027-02-28T10:00:00.000Z')
    expect(deletionDeadline(new Date('2026-12-31T10:00:00Z')).toISOString()).toBe('2027-01-31T10:00:00.000Z')
  })
})

describe('deletionMode', () => {
  it('is `request` unless the instance says `immediate`', () => {
    expect([undefined, '', 'x', 'request', 'immediate'].map(deletionMode))
      .toEqual(['request', 'request', 'request', 'request', 'immediate'])
  })
})
