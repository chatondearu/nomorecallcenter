import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { setupFailure } from './setup-errors'

const refusal = (status: number, data: { code?: string, message?: string }) => ({ status, data })

// Read from the API source, so that a changed message fails here.
const authSource = readFileSync(new URL('../../../app/server/lib/auth.ts', import.meta.url), 'utf8')
const reserved = refusal(403, { message: /const RESERVED_ADDRESS = '([^']+)'/.exec(authSource)?.[1] })

describe('setupFailure', () => {
  it('tells a reserved address from an instance set up meanwhile', () => {
    expect(setupFailure(reserved, true).on).toBe('email')
    expect(setupFailure(refusal(403, { message: 'Public sign-up is disabled.' }), false).on).toBe('already')
  })

  it('asks to wait after a rate limit, not to retry', () => {
    const { on, message } = setupFailure(refusal(429, {}), true)
    expect(on).toBe('form')
    expect(message).toContain('Patientez')
    expect(message).not.toContain('Réessayez')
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
