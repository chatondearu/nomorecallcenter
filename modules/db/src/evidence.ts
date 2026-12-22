import { hashCallerNumber, normalizeCallerNumber } from './events.js'

/**
 * Evidence for a shared-list pattern, counted from call events without reading a clear number
 * (ADR-010). Phones match shared entries as prefixes, so only a full number is "exact".
 */
export function isFullNumber(pattern: string, matchType: string): boolean {
  const digits = normalizeCallerNumber(pattern)
  if (!digits)
    return false
  // A French number is 33 + 9 digits; elsewhere the proposer's match type is all we have.
  return digits.startsWith('33') ? digits.length >= 11 : matchType === 'exact'
}

/**
 * Identity of a pattern as phones see it: `0162` and `33162` block the same numbers.
 * Compare patterns through this, never as raw strings.
 */
export function patternKey(pattern: string): string {
  return normalizeCallerNumber(pattern) ?? pattern
}

export interface CallGroup {
  prefix: string | null
  numberHash: string | null
  count: number
}

/**
 * `count` is null when nothing certain matched and some events cannot be told apart: a stored
 * prefix (8 digits at most) is shorter than the pattern. `exact: false` means "at least".
 */
export function countMatchingCalls(
  pattern: string,
  matchType: string,
  groups: readonly CallGroup[],
): { count: number | null, exact: boolean } {
  const digits = normalizeCallerNumber(pattern)
  if (!digits)
    return { count: null, exact: false }

  const full = isFullNumber(pattern, matchType)
  const hash = full ? hashCallerNumber(digits) : null
  let matched = 0
  let unknown = 0

  for (const group of groups) {
    const prefix = normalizeCallerNumber(group.prefix)
    if (full && group.numberHash) {
      if (group.numberHash === hash)
        matched += group.count
    }
    else if (!full && prefix?.startsWith(digits)) {
      matched += group.count
    }
    else if (!prefix || digits.startsWith(prefix)) {
      unknown += group.count
    }
  }

  if (!unknown)
    return { count: matched, exact: true }
  return { count: matched || null, exact: false }
}
