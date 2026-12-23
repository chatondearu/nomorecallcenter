/** Events page: stable rows over a polled feed, and the time wording. */

/**
 * Rows already on screen keep their place and take the fresh data (ADM-06); the others
 * wait in `waiting`. With nothing on screen nothing can move, so everything is shown.
 */
export function mergeFeed<T extends { id: string }>(shown: T[], latest: T[]): { rows: T[], waiting: number } {
  if (!shown.length)
    return { rows: latest, waiting: 0 }
  const fresh = new Map(latest.map(event => [event.id, event]))
  const rows = shown.map(event => fresh.get(event.id) ?? event)
  const ids = new Set(shown.map(event => event.id))
  return { rows, waiting: latest.filter(event => !ids.has(event.id)).length }
}

const clock = (date: Date) => date.toLocaleTimeString('fr-FR')

/** "14:02:05" today, else "20 déc. 14:02:05". */
export function formatEventTime(iso: string, now: Date = new Date()): string {
  const date = new Date(iso)
  if (date.toDateString() === now.toDateString())
    return clock(date)
  return `${date.toLocaleDateString('fr-FR', { day: 'numeric', month: 'short' })} ${clock(date)}`
}

/** Inside a sentence: "aujourd’hui à 14:02:05", "le 20 déc. 2026 à 14:02:05". */
export function eventMoment(iso: string, now: Date = new Date()): string {
  const date = new Date(iso)
  const day = date.toDateString() === now.toDateString()
    ? 'aujourd’hui'
    : `le ${date.toLocaleDateString('fr-FR', { day: 'numeric', month: 'short', year: 'numeric' })}`
  return `${day} à ${clock(date)}`
}
