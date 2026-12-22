import { describe, expect, it } from 'vitest'
import tokens from '../../../design/tokens/md3-colors.json'
import { md3Theme, schemeToCssVars } from './m3'
import { nmccPreset, tokenPreflight } from './preset'

describe('md3 theme', () => {
  it('reads the generated roles: seed #1A6352, light primary #0f6b57', () => {
    expect(tokens.seed).toBe('#1A6352')
    expect(md3Theme.light.primary).toBe('#0f6b57')
    expect(md3Theme.dark.primary).not.toBe(md3Theme.light.primary)
    expect(Object.keys(md3Theme.dark)).toEqual(Object.keys(md3Theme.light))
  })

  it('keeps the static default aliases equal to their role in light', () => {
    for (const name of ['primary', 'secondary', 'tertiary', 'error']) {
      expect(md3Theme.palettes[name]!.DEFAULT).toBe(`var(--um3-${name})`)
      expect(md3Theme.palettes[name]![40], name).toBe(md3Theme.light[name])
    }
  })
})

describe('token preflight', () => {
  const css = tokenPreflight()
  const [lightBlock, darkBlock] = css.split('@media (prefers-color-scheme: dark)')

  it('declares every role of the JSON, light then dark under the OS setting', () => {
    for (const [name, value] of Object.entries(schemeToCssVars(tokens.light)))
      expect(lightBlock).toContain(`${name}: ${value};`)
    for (const [name, value] of Object.entries(schemeToCssVars(tokens.dark)))
      expect(darkBlock).toContain(`${name}: ${value};`)
    expect(css).not.toContain('.dark')
  })

  it('declares the fixed brand colours once', () => {
    for (const [name, value] of Object.entries(tokens.brand))
      expect(lightBlock).toContain(`--brand-${name}: ${value};`)
    expect(darkBlock).not.toContain('--brand-')
  })

  it('maps status, accent and brand classes to the variables', () => {
    const { colors } = nmccPreset().theme as { colors: Record<string, Record<string, string>> }
    expect(colors.status!.blocked).toBe('var(--um3-status-blocked)')
    expect(colors.system!['on-status-watch-container']).toBe('var(--um3-on-status-watch-container)')
    expect(colors.system!['accent-container']).toBe('var(--um3-accent-container)')
    expect(colors.brand!.pine).toBe('var(--brand-pine)')
  })
})
