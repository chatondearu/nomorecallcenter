import { describe, expect, it } from 'vitest'
import { hashCallerNumber } from './events.js'
import { countMatchingCalls, isFullNumber, patternKey } from './evidence.js'

describe('patternKey', () => {
  it('gives the national and international spellings one identity', () => {
    expect(patternKey('0162')).toBe(patternKey('33162'))
    expect(patternKey('0033162')).toBe(patternKey('0162'))
    expect(patternKey('0163')).not.toBe(patternKey('0162'))
  })
})

const call = (prefix: string | null, count: number, number?: string) => ({
  prefix,
  numberHash: number ? hashCallerNumber(number) : null,
  count,
})

describe('countMatchingCalls', () => {
  it('counts a prefix across national and international forms', () => {
    const groups = [call('01990012', 2), call('33199001', 3), call('06123456', 5)]
    expect(countMatchingCalls('019900', 'prefix', groups)).toEqual({ count: 5, exact: true })
  })

  it('says "at least" or nothing when the stored prefix is shorter than the pattern', () => {
    expect(countMatchingCalls('019900123', 'prefix', [call('01990012', 2)]))
      .toEqual({ count: null, exact: false })
    expect(countMatchingCalls('0199001', 'prefix', [call('01990012', 2), call('0199', 1)]))
      .toEqual({ count: 2, exact: false })
  })

  it('counts a full number by its hash', () => {
    const groups = [call('33261910', 3, '33261910077'), call('33261910', 4, '33261910078')]
    expect(countMatchingCalls('0261910077', 'exact', groups)).toEqual({ count: 3, exact: true })
  })

  it('treats a short "exact" pattern as a prefix, as phones do', () => {
    expect(isFullNumber('0612', 'exact')).toBe(false)
    expect(isFullNumber('0261910077', 'prefix')).toBe(true)
  })
})
