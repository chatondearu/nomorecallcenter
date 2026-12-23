import { describe, expect, it } from 'vitest'
import { memberEvent } from './member-event'

describe('memberEvent', () => {
  it('leaves the number hash and the clear number out of a stored row', () => {
    const row = {
      id: '1',
      prefix: '33612345',
      action: 'blocked',
      occurredAt: new Date('2026-12-23T10:00:00Z'),
      numberHash: 'a'.repeat(64),
      callerNumber: '33612345678',
      userId: 'u',
    }
    expect(memberEvent(row)).toEqual({
      id: '1',
      prefix: '33612345',
      action: 'blocked',
      occurredAt: '2026-12-23T10:00:00.000Z',
    })
  })
})
