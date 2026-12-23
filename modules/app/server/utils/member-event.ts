/**
 * A call event as members read it. Never the number hash (ADR-014): anyone who can post a
 * guessed number and read hashes can tell which guess matches another member's call.
 * The admin feed builds its own shape.
 */
export function memberEvent(row: { id: string, prefix: string | null, action: string, occurredAt: Date }) {
  return {
    id: row.id,
    prefix: row.prefix,
    action: row.action,
    occurredAt: row.occurredAt.toISOString(),
  }
}
