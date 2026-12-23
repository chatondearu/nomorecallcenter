import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createAnnouncer } from './announcer'

describe('createAnnouncer', () => {
  beforeEach(() => {
    vi.useFakeTimers()
  })
  afterEach(() => {
    vi.useRealTimers()
  })

  it('empties the region before each of two consecutive announcements', () => {
    const region = { value: '' }
    const announcer = createAnnouncer(region)
    for (let poll = 0; poll < 2; poll++) {
      announcer.repeat('Compteurs mis à jour.')
      expect(region.value).toBe('')
      vi.runAllTimers()
      expect(region.value).toBe('Compteurs mis à jour.')
    }
  })

  it('drops a pending sentence when the text is replaced', () => {
    const region = { value: '' }
    const announcer = createAnnouncer(region)
    announcer.repeat('Compteurs mis à jour.')
    announcer.set('Données non actualisées.')
    vi.runAllTimers()
    expect(region.value).toBe('Données non actualisées.')
  })
})
