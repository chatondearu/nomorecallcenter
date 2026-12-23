/**
 * Writes the text of an `aria-live` region. A screen reader only reads a change it
 * can see, so a repeated sentence needs the region emptied for a moment first.
 */
export function createAnnouncer(region: { value: string }) {
  let timer: ReturnType<typeof setTimeout> | undefined

  /** Replaces the text at once and drops a pending one: an unchanged text stays silent. */
  function set(text: string) {
    clearTimeout(timer)
    region.value = text
  }

  /** Reads `text` even when it is the last sentence that was read. */
  function repeat(text: string) {
    set('')
    // Not `nextTick`: both changes would reach the screen reader as none.
    timer = setTimeout(() => {
      region.value = text
    }, 100)
  }

  return { set, repeat }
}
