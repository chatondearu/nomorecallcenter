import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { ANDROID_BUNDLE_URL, loadArcepLists, renderAndroidBundle } from './arcep-lists.js'

const source = loadArcepLists()

describe('ARCEP lists', () => {
  it('has a committed Android bundle matching the source file (else run `pnpm lists:bundle`)', () => {
    expect(readFileSync(ANDROID_BUNDLE_URL, 'utf8')).toBe(renderAndroidBundle(source))
  })

  it('holds the prefixes of PLAN-134, the five overseas ones excepted', () => {
    expect(Object.fromEntries(source.lists.map(list => [list.slug, list.prefixes.join(' ')]))).toEqual({
      'fr-npv': '0162 0163 0270 0271 0377 0378 0424 0425 0568 0569 09475 09476 09477 09478 09479 0948 0949',
      'fr-premium-0892': '0892',
    })
  })
})
