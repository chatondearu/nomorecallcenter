import { readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { createGenerator } from 'unocss'
import { describe, expect, it } from 'vitest'
import tokens from '../../../design/tokens/md3-colors.json'
import config from '../uno.config'
import { md3Theme, schemeToCssVars } from './m3'
import { nmccPreset, tokenPreflight, typeScale } from './preset'

async function cssOf(classes: string) {
  const uno = await createGenerator(config)
  return (await uno.generate(classes, { preflights: false })).css
}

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

describe('web density profile', () => {
  it('type roles are the --type-* table of the generated tokens.css', () => {
    const css = readFileSync(
      fileURLToPath(new URL('../../../design/prototypes/assets/tokens.css', import.meta.url)),
      'utf8',
    )
    const generated = Object.fromEntries(
      [...css.matchAll(/--type-([a-z-]+): (\d+) ([\d.]+rem)\/([\d.]+rem) /g)]
        .map(([, role, weight, size, leading]) => [role, [Number(weight), size, leading]]),
    )
    expect(Object.keys(generated)).toHaveLength(15)
    expect(typeScale).toEqual(generated)
  })

  it('a type role is one shortcut: size, line height and weight', async () => {
    expect(await cssOf('text-title-lg')).toContain('.text-title-lg{font-size:1.375rem;font-weight:400;line-height:1.75rem;}')
    // Body is 14 / 20 by default (main.css); the site expression is 16 / 24.
    expect(await cssOf('site')).toContain('.site{font-size:1rem;font-weight:400;line-height:1.5rem;}')
    expect(await cssOf('num')).toContain('tabular-nums')
  })

  it('controls are 40 px with an 8 px radius, cards 12 px, touch targets 44 px', async () => {
    const css = await cssOf('min-h-control rounded-control rounded-card max-md:min-h-target')
    expect(css).toContain('.min-h-control{min-height:40px;}')
    expect(css).toContain('.rounded-control{border-radius:8px;}')
    expect(css).toContain('.rounded-card{border-radius:12px;}')
    expect(css).toMatch(/@media \(max-width: 767\.9px\)\{\s*\.max-md\\:min-h-target\{min-height:44px;\}/)
  })

  it('the touch target wins over the control heights it is paired with', async () => {
    // Same specificity: the media rule must come last in the stylesheet.
    const css = await cssOf('min-h-8 min-h-9 min-h-control max-md:min-h-target')
    for (const height of ['.min-h-8{', '.min-h-9{', '.min-h-control{'])
      expect(css.indexOf(height), height).toBeLessThan(css.indexOf('.max-md\\:min-h-target{'))
  })

  it('a card can repaint the button in its action slot', async () => {
    // `!important`: the child selector has the specificity of the button's own colour classes.
    const css = await cssOf('[&>*]:!bg-system-on-primary [&>*]:!text-system-primary')
    expect(css).toMatch(/>\*\{background-color:var\(--um3-on-primary\) !important;\}/)
    expect(css).toMatch(/>\*\{color:var\(--um3-primary\) !important;\}/)
  })

  it('the state layer is 8 % of the content colour on hover and 12 % when pressed', async () => {
    const css = await cssOf('state-layer')
    expect(css).toContain('.state-layer:hover{--state-layer:color-mix(in srgb,currentColor 8%,transparent);}')
    expect(css).toContain('.state-layer:active{--state-layer:color-mix(in srgb,currentColor 12%,transparent);}')
  })

  it('fonts are the self-hosted families, with no font provider', async () => {
    expect(await cssOf('font-sans')).toContain('font-family:"Roboto Flex Variable"')
    expect(await cssOf('font-mono')).toContain('font-family:"Roboto Mono Variable"')
    const unoConfig = readFileSync(fileURLToPath(new URL('../uno.config.ts', import.meta.url)), 'utf8')
    expect(unoConfig).not.toContain('presetWebFonts')
  })

  it('partial-opacity roles resolve', async () => {
    const css = await cssOf('bg-scrim bg-disabled text-disabled border-disabled hover:bg-row-hover')
    expect(css).toContain('background-color:color-mix(in srgb,var(--um3-scrim) 32%,transparent)')
    expect(css).toContain('background-color:color-mix(in srgb,var(--um3-on-surface) 12%,transparent)')
    expect(css).toContain('color:color-mix(in srgb,var(--um3-on-surface) 38%,transparent)')
    expect(css).toContain('border-color:color-mix(in srgb,var(--um3-on-surface) 12%,transparent)')
    expect(css).toContain(':hover{background-color:color-mix(in srgb,var(--um3-on-surface) 4%,transparent)')
  })
})
