import { describe, expect, it } from 'vitest'
import { eventMoment, formatEventTime, mergeFeed } from './event-feed'

describe('mergeFeed', () => {
  const a = { id: 'a', reveal: null as string | null }
  const b = { id: 'b', reveal: null as string | null }

  it('shows everything when nothing is on screen', () => {
    expect(mergeFeed([], [b, a])).toEqual({ rows: [b, a], waiting: 0 })
  })

  it('keeps the rows in place, refreshes them and counts the new ones', () => {
    const revealed = { id: 'a', reveal: 'x' }
    expect(mergeFeed([a], [b, revealed])).toEqual({ rows: [revealed], waiting: 1 })
  })

  it('keeps a row that left the feed until the new ones are shown', () => {
    expect(mergeFeed([a], [b])).toEqual({ rows: [a], waiting: 1 })
  })
})

describe('event times', () => {
  const now = new Date(2026, 11, 22, 15, 0, 0)
  const today = new Date(2026, 11, 22, 14, 2, 5).toISOString()
  const older = new Date(2026, 11, 20, 9, 12, 0).toISOString()

  it('names the day only when it is not today', () => {
    expect(formatEventTime(today, now)).toBe('14:02:05')
    expect(formatEventTime(older, now)).toBe('20 déc. 09:12:00')
    expect(eventMoment(today, now)).toBe('aujourd’hui à 14:02:05')
    expect(eventMoment(older, now)).toBe('le 20 déc. 2026 à 09:12:00')
  })
})
