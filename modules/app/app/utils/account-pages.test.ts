import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { accountFailure } from './account-errors'

const read = (path: string) => readFileSync(new URL(path, import.meta.url), 'utf8')

describe('/account-deletion', () => {
  it('names the app, the developer and the way to delete, in both languages', () => {
    const page = read('../pages/account-deletion.vue')
    for (const text of ['<article id="fr" lang="fr"', '<article id="en" lang="en"', 'nomorecallcenter', 'Neo Matix Limited', '/compte', 'contact@neomatix.ltd'])
      expect(page).toContain(text)
    expect(page).toContain('<DeletionScope lang="fr"')
    expect(page).toContain('<DeletionScope lang="en"')
  })
})

describe('accountFailure', () => {
  it('tells a wrong password from an unreachable instance', () => {
    expect(accountFailure({ status: 400 })).toBe('Mot de passe incorrect.')
    expect(accountFailure(new Error('offline'))).toContain('injoignable')
  })
})
