import { createHash, createHmac } from 'node:crypto'
import { describe, expect, it } from 'vitest'
import {
  eventsRetentionDays,
  hashCallerNumber,
  isEventAction,
  keyNumberHash,
  normalizeCallerNumber,
  normalizeEventHash,
  normalizeEventPrefix,
  retentionCutoff,
  revealsRetentionCutoff,
} from './events.js'

describe('normalizeEventPrefix', () => {
  it('accepts short digit prefixes', () => {
    expect(normalizeEventPrefix('0892')).toBe('0892')
    expect(normalizeEventPrefix('+33 6 12')).toBe('33612')
  })

  it('rejects clear full numbers (>8 digits)', () => {
    expect(normalizeEventPrefix('0612345678')).toBeNull()
    expect(normalizeEventPrefix('33612345678')).toBeNull()
  })
})

describe('normalizeCallerNumber', () => {
  it('canonicalizes FR national and international forms', () => {
    expect(normalizeCallerNumber('0612345678')).toBe('33612345678')
    expect(normalizeCallerNumber('+33 6 12 34 56 78')).toBe('33612345678')
    expect(normalizeCallerNumber('1')).toBeNull()
  })

  it('keys the hash of the normalized digits with the instance secret', () => {
    const sha = createHash('sha256').update('33612345678').digest('hex')
    const hash = hashCallerNumber('33612345678')
    expect(hash).toBe(createHmac('sha256', 'test-secret').update(sha).digest('hex'))
    expect(hash).toBe(keyNumberHash(sha))
    expect(hash).not.toBe(keyNumberHash(sha, 'another-secret'))
    expect(hash).not.toBe(sha)
  })

  it('refuses to hash without a secret', () => {
    expect(() => keyNumberHash('a'.repeat(64), '')).toThrow('NUMBER_HASH_SECRET')
  })
})

describe('normalizeEventHash', () => {
  it('accepts 64-char hex', () => {
    const h = 'a'.repeat(64)
    expect(normalizeEventHash(h)).toBe(h)
  })

  it('rejects short or non-hex', () => {
    expect(normalizeEventHash('abc')).toBeNull()
    expect(normalizeEventHash(`${'g'.repeat(64)}`)).toBeNull()
  })
})

describe('isEventAction', () => {
  it('accepts known actions', () => {
    expect(isEventAction('blocked')).toBe(true)
    expect(isEventAction('nope')).toBe(false)
  })
})

describe('retention', () => {
  it('defaults to 90 days', () => {
    expect(eventsRetentionDays(undefined)).toBe(90)
    expect(eventsRetentionDays('0')).toBe(90)
  })

  it('computes cutoff', () => {
    const now = new Date('2026-10-14T12:00:00.000Z')
    const cut = retentionCutoff(now, 7)
    expect(cut.toISOString()).toBe('2026-10-07T12:00:00.000Z')
  })

  it('keeps reveal records 365 days', () => {
    const cut = revealsRetentionCutoff(new Date('2026-12-22T12:00:00.000Z'))
    expect(cut.toISOString()).toBe('2025-12-22T12:00:00.000Z')
  })
})
