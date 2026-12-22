/** French wording for the patterns of the shared list (moderation and shared list pages). */

/** At or above this many numbers a prefix is flagged as broad. */
export const BROAD_PREFIX_NUMBERS = 1_000_000

const integer = new Intl.NumberFormat('fr-FR')

/** Same canonical form as the phone matcher: no leading `00`, national `0…` → `33…`. */
function canonical(pattern: string): string {
  const digits = pattern.replace(/^00/, '')
  return digits.startsWith('0') ? `33${digits.slice(1)}` : digits
}

/** "+33 1 99 00" for a French pattern; other digits are shown as they are. */
export function formatPattern(pattern: string): string {
  const digits = canonical(pattern)
  if (!digits.startsWith('33') || digits.length < 3)
    return pattern
  const groups = digits.slice(3).match(/.{1,2}/g) ?? []
  return ['+33', digits[2], ...groups].join(' ')
}

/** Numbers a French prefix covers (33 + 9 digits); null when the plan is unknown. */
export function patternCoverage(pattern: string): number | null {
  const digits = canonical(pattern)
  return digits.startsWith('33') && digits.length <= 11 ? 10 ** (11 - digits.length) : null
}

export function coverageLabel(count: number): string {
  if (count < BROAD_PREFIX_NUMBERS)
    return `${integer.format(count)} ${count > 1 ? 'numéros' : 'numéro'}`
  const millions = count / 1_000_000
  return `${integer.format(millions)} ${millions > 1 ? 'millions' : 'million'} de numéros`
}

export function isBroadPattern(pattern: string, fullNumber: boolean): boolean {
  if (fullNumber)
    return false
  const coverage = patternCoverage(pattern)
  return coverage === null ? canonical(pattern).length <= 5 : coverage >= BROAD_PREFIX_NUMBERS
}

/** Match type in words, with the coverage when it is known. */
export function describePattern(pattern: string, fullNumber: boolean): string {
  if (fullNumber)
    return 'Numéro exact'
  const coverage = patternCoverage(pattern)
  return coverage === null ? 'Préfixe' : `Préfixe · ${coverageLabel(coverage)}`
}

/** "41", "au moins 3", or "—" when the stored prefixes cannot tell. */
export function formatCallCount(count: number | null, exact: boolean): string {
  if (count === null)
    return '—'
  return exact ? integer.format(count) : `au moins ${integer.format(count)}`
}

/** "20 déc. 2026" */
export function formatDay(iso: string): string {
  return new Date(iso).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short', year: 'numeric' })
}

/** "aujourd’hui 09:12", "hier 18:20", else the day. */
export function formatReceived(iso: string, now: Date = new Date()): string {
  const date = new Date(iso)
  const time = date.toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' })
  if (date.toDateString() === now.toDateString())
    return `aujourd’hui ${time}`
  const yesterday = new Date(now)
  yesterday.setDate(yesterday.getDate() - 1)
  return date.toDateString() === yesterday.toDateString() ? `hier ${time}` : formatDay(iso)
}
