import { existsSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { addSpecimenPage } from './register'

describe('parity specimen page', () => {
  it('is no route of a normal build', () => {
    const pages: { path: string, file?: string }[] = []
    addSpecimenPage(pages, {})
    addSpecimenPage(pages, { NMCC_UI_PARITY: '0' })
    expect(pages).toEqual([])
  })

  it('is registered under the parity flag', () => {
    const pages: { path: string, file?: string }[] = []
    addSpecimenPage(pages, { NMCC_UI_PARITY: '1' })
    expect(pages.map(page => page.path)).toEqual(['/__parity'])
    expect(existsSync(pages[0]!.file!)).toBe(true)
  })
})
