import { describe, expect, it } from 'vitest'
import { describePattern, formatCallCount, formatPattern, formatReceived, isBroadPattern } from './sharedPattern'

// Intl groups with narrow or plain no-break spaces.
const plain = (text: string) => text.replace(/\s/g, ' ')

describe('shared patterns', () => {
  it('writes national and international forms the same way', () => {
    expect(formatPattern('0199 00'.replace(' ', ''))).toBe('+33 1 99 00')
    expect(formatPattern('336')).toBe('+33 6')
    expect(formatPattern('4420')).toBe('4420')
  })

  it('names the coverage and flags a broad prefix from one million numbers', () => {
    expect(plain(describePattern('06', false))).toBe('Préfixe · 100 millions de numéros')
    expect(plain(describePattern('019900', false))).toBe('Préfixe · 10 000 numéros')
    expect(describePattern('0261910077', true)).toBe('Numéro exact')
    expect(isBroadPattern('06123', false)).toBe(false)
    expect(isBroadPattern('0612', false)).toBe(true)
  })

  it('says what is not known', () => {
    expect(formatCallCount(null, false)).toBe('—')
    expect(formatCallCount(3, false)).toBe('au moins 3')
  })

  it('dates relative to today', () => {
    const now = new Date(2026, 11, 23, 12, 0)
    expect(formatReceived(new Date(2026, 11, 22, 18, 20).toISOString(), now)).toBe('hier 18:20')
  })
})
