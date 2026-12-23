import { describe, expect, it } from 'vitest'
import { publicInstanceUrl } from './instance-url'

describe('publicInstanceUrl', () => {
  it('prefers the configured address, without a trailing slash', () => {
    expect(publicInstanceUrl('https://appels.example.org/', 'http://127.0.0.1:3000')).toBe('https://appels.example.org')
  })

  it('falls back to the request origin', () => {
    expect(publicInstanceUrl('', 'http://127.0.0.1:3000')).toBe('http://127.0.0.1:3000')
    expect(publicInstanceUrl(undefined, 'http://lan:3000')).toBe('http://lan:3000')
  })
})
