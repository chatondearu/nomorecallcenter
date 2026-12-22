import { describe, expect, it } from 'vitest'
import { signupFailure } from './signup-errors'

const refusal = (status: number, data: { code?: string, message?: string }) =>
  signupFailure({ status, data })

describe('signupFailure', () => {
  it('switches to the invalid state when the invitation is refused', () => {
    expect(refusal(403, { message: 'Invite not found, used, or expired' })).toEqual({ invalidInvite: true })
  })

  it('maps each other refusal to its own French sentence', () => {
    const failures = [
      refusal(403, { message: 'Invite email does not match registration email' }),
      refusal(422, { code: 'USER_ALREADY_EXISTS_USE_ANOTHER_EMAIL' }),
      refusal(400, { code: 'PASSWORD_TOO_SHORT' }),
      signupFailure(new Error('fetch failed')),
      refusal(500, { message: 'secret server text' }),
    ]
    const messages = failures.map(failure => (failure.invalidInvite ? '' : failure.message))

    expect(new Set(messages).size).toBe(failures.length)
    expect(messages.join()).not.toMatch(/Invite|secret|fetch/)
  })
})
