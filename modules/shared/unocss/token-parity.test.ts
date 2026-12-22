// UI parity, layer 1, web side (ADR-013): what the preset emits against the generated JSON.
import { createGenerator } from 'unocss'
import { describe, expect, it } from 'vitest'
import tokens from '../../../design/tokens/md3-colors.json'
import config from '../uno.config'
import { toKebab } from './m3'

/** `--um3-on-primary: #fff;` -> `{ '--um3-on-primary': '#fff' }`. */
function customProperties(css: string) {
  return Object.fromEntries([...css.matchAll(/(--[a-z0-9-]+): (#[0-9a-f]{6});/g)].map(m => [m[1]!, m[2]!]))
}

function differences(theme: string, prefix: string, roles: Record<string, string>, found: Record<string, string>) {
  return Object.entries(roles)
    .map(([role, expected]) => ({ role, expected, got: found[`--${prefix}-${toKebab(role)}`] }))
    .filter(({ expected, got }) => got !== expected)
    .map(({ role, expected, got }) => `web ${theme} ${role}: expected ${expected}, found ${got ?? 'nothing'}`)
}

describe('token parity: preset output = md3-colors.json', () => {
  it('every role, light and dark, and the brand colours', async () => {
    const uno = await createGenerator(config)
    const { css } = await uno.generate('', { preflights: true })
    const [light, dark, ...rest] = css.split('@media (prefers-color-scheme: dark)')
    expect(rest).toHaveLength(0)

    expect([
      ...differences('light', 'um3', tokens.light, customProperties(light!)),
      ...differences('dark', 'um3', tokens.dark, customProperties(dark!)),
      ...differences('brand', 'brand', tokens.brand, customProperties(light!)),
    ]).toEqual([])
  })
})
