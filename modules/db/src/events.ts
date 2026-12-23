import { createHash, createHmac } from 'node:crypto'
import process from 'node:process'

/** ADR-006 call-event actions */
export const EVENT_ACTIONS = ['screened', 'blocked', 'allowed'] as const
export type EventAction = typeof EVENT_ACTIONS[number]

/** Prefix length bound: long enough for FR ranges, short enough to reject clear full numbers. */
export const EVENT_PREFIX_MIN = 2
export const EVENT_PREFIX_MAX = 8

/** SHA-256 hex length */
export const EVENT_HASH_LENGTH = 64

const HASH_RE = /^[a-f0-9]{64}$/i

export function isEventAction(value: unknown): value is EventAction {
  return typeof value === 'string' && (EVENT_ACTIONS as readonly string[]).includes(value)
}

/** Digits-only prefix 2–8 chars (rejects clear full national numbers). */
export function normalizeEventPrefix(raw: unknown): string | null {
  if (typeof raw !== 'string')
    return null
  const digits = raw.replace(/\D/g, '')
  if (digits.length < EVENT_PREFIX_MIN || digits.length > EVENT_PREFIX_MAX)
    return null
  return digits
}

/**
 * Clear caller number stored on the event (ADR-010).
 * Same FR canonical form as the Android matcher: digits, drop leading 00, national 0… → 33….
 */
export function normalizeCallerNumber(raw: unknown): string | null {
  if (typeof raw !== 'string')
    return null
  let digits = raw.replace(/\D/g, '')
  if (digits.startsWith('00'))
    digits = digits.slice(2)
  if (digits.startsWith('0'))
    digits = `33${digits.slice(1)}`
  if (digits.length < 2 || digits.length > 15)
    return null
  return digits
}

/**
 * HMAC-SHA-256 of an unkeyed SHA-256 hex, with the instance secret. Keying the SHA-256 rather
 * than the digits lets stored hashes, and hashes sent by older clients, be keyed too.
 */
export function keyNumberHash(sha256Hex: string, secret = process.env.NUMBER_HASH_SECRET): string {
  if (!secret)
    throw new Error('NUMBER_HASH_SECRET is not set (see doc/deployment.md)')
  return createHmac('sha256', secret).update(sha256Hex, 'utf8').digest('hex')
}

/** Display hash of the normalized digits, stored in `call_events.number_hash`. */
export function hashCallerNumber(normalizedDigits: string): string {
  return keyNumberHash(createHash('sha256').update(normalizedDigits, 'utf8').digest('hex'))
}

/** Lowercase SHA-256 hex, or null if invalid. */
export function normalizeEventHash(raw: unknown): string | null {
  if (typeof raw !== 'string')
    return null
  const trimmed = raw.trim().toLowerCase()
  if (!HASH_RE.test(trimmed))
    return null
  return trimmed
}

/** Default retention days when EVENTS_RETENTION_DAYS is unset/invalid. */
export const DEFAULT_EVENTS_RETENTION_DAYS = 90

export function eventsRetentionDays(envValue: string | undefined = process.env.EVENTS_RETENTION_DAYS): number {
  const n = Number(envValue)
  if (!Number.isFinite(n) || n < 1)
    return DEFAULT_EVENTS_RETENTION_DAYS
  return Math.floor(n)
}

/** Reveal records outlive the events they protect (ADR-011): 12 months, not configurable. */
export const REVEALS_RETENTION_DAYS = 365

export function revealsRetentionCutoff(now: Date = new Date()): Date {
  return new Date(now.getTime() - REVEALS_RETENTION_DAYS * 86_400_000)
}

export function retentionCutoff(now: Date = new Date(), days: number = eventsRetentionDays()): Date {
  return new Date(now.getTime() - days * 86_400_000)
}
