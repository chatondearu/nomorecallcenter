import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'

const read = (path: string) => readFileSync(new URL(path, import.meta.url), 'utf8')

describe('/privacy', () => {
  it('has both languages and the contact', () => {
    const page = read('../pages/privacy.vue')
    expect(page).toContain('<article id="fr" lang="fr"')
    expect(page).toContain('<article id="en" lang="en"')
    expect(page).toContain('contact@neomatixlimited.eu')
  })

  it('is linked from the site footer', () => {
    expect(read('../components/site/Footer.vue')).toContain('href: \'/privacy\'')
  })
})
