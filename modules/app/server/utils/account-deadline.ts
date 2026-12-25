export type DeletionMode = 'request' | 'immediate'

/** Anything but `immediate`, unset included, means `request`. */
export function deletionMode(value: string | null | undefined): DeletionMode {
  return value === 'immediate' ? 'immediate' : 'request'
}

/** One calendar month after the request (GDPR Art. 12(3)); 31 January gives the end of February. */
export function deletionDeadline(requestedAt: Date): Date {
  const deadline = new Date(requestedAt)
  deadline.setUTCMonth(deadline.getUTCMonth() + 1)
  // Overflowed into the month after next: back to the last day of the next one.
  if (deadline.getUTCDate() !== requestedAt.getUTCDate())
    deadline.setUTCDate(0)
  return deadline
}
