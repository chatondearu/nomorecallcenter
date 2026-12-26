import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'

const read = (path: string) => readFileSync(new URL(path, import.meta.url), 'utf8')

describe('/terms', () => {
  it('has both languages and the contact', () => {
    const page = read('../pages/terms.vue')
    expect(page).toContain('<article id="fr" lang="fr"')
    expect(page).toContain('<article id="en" lang="en"')
    expect(page).toContain('contact@neomatix.ltd')
  })

  it('is linked where the privacy policy is', () => {
    expect(read('../components/site/Footer.vue')).toContain('href: \'/terms\'')
    for (const path of ['../pages/compte.vue', '../pages/rejoindre.vue'])
      expect(read(path)).toContain('href="/terms"')
    for (const href of ['href="/terms#fr"', 'href="/terms#en"'])
      expect(read('../pages/account-deletion.vue')).toContain(href)
  })
})
