import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'

const page = readFileSync(new URL('../pages/rejoindre.vue', import.meta.url), 'utf8')

describe('/rejoindre headings', () => {
  // The view watcher focuses `main h1`: a heading without tabindex cannot take it.
  it('lets every view state focus its title', () => {
    const headings = page.match(/<h1[^>]*>/g) ?? []
    expect(headings).toHaveLength(4)
    for (const heading of headings)
      expect(heading).toContain('tabindex="-1"')
  })
})
