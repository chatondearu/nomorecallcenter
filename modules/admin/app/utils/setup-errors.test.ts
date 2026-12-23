import { describe, expect, it } from 'vitest'
import { setupFailure } from './setup-errors'

const refusal = (status: number, data: { code?: string, message?: string }) => ({ status, data })
const reserved = refusal(403, { message: 'Only the bootstrap admin email may register on an empty instance' })

describe('setupFailure', () => {
  it('tells a reserved address from an instance set up meanwhile', () => {
    expect(setupFailure(reserved, true).on).toBe('email')
    expect(setupFailure(refusal(403, { message: 'Public sign-up is disabled.' }), false).on).toBe('already')
  })

  it('maps each other refusal to its place, without server text', () => {
    const failures = [
      setupFailure(refusal(400, { code: 'PASSWORD_TOO_SHORT' }), true),
      setupFailure(refusal(403, { message: 'Invalid origin' }), true),
      setupFailure(refusal(500, { message: 'secret server text' }), true),
      setupFailure(new Error('fetch failed'), null),
    ]

    expect(failures.map(failure => failure.on)).toEqual(['password', 'form', 'form', 'unreachable'])
    expect(failures.map(failure => failure.message).join()).not.toMatch(/Invalid|secret|fetch/)
  })
})
