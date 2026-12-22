import { readdirSync, readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { describe, expect, it } from 'vitest'
import { md3Theme } from '../../unocss/m3'

const dir = dirname(fileURLToPath(import.meta.url))

function source(name: string) {
  return readFileSync(join(dir, name), 'utf8')
}

/** `text-system-on-primary` -> `onPrimary`, `text-status-blocked` -> `statusBlocked`. */
function roleOf(className: string) {
  return className
    .replace(/^(?:text|bg|border)-(?:system-)?/, '')
    .replace(/-([a-z])/g, (_, letter: string) => letter.toUpperCase())
}

function hexOf(scheme: 'light' | 'dark', className: string) {
  const value = md3Theme[scheme][roleOf(className)]
  if (value === undefined)
    throw new Error(`no ${scheme} role for ${className}`)
  return value
}

function luminance(hex: string) {
  const [r, g, b] = [1, 3, 5]
    .map(i => Number.parseInt(hex.slice(i, i + 2), 16) / 255)
    .map(c => (c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4))
  return 0.2126 * r! + 0.7152 * g! + 0.0722 * b!
}

/** WCAG 2.x contrast ratio between two hex colours. */
function contrast(a: string, b: string) {
  const [hi, lo] = [luminance(a), luminance(b)].sort((x, y) => y - x)
  return (hi! + 0.05) / (lo! + 0.05)
}

type Pair = [foreground: string, background: string]

// Text painted by each component, as (text class, background class). 4.5:1.
const TEXT_PAIRS: Record<string, Pair[]> = {
  'FilledButton.vue': [['text-system-on-primary', 'bg-system-primary']],
  'ProtectionCard.vue': [
    ['text-system-on-primary-container', 'bg-system-primary-container'],
    ['text-system-on-primary', 'bg-system-primary'],
  ],
  'TtlChips.vue': [
    ['text-system-on-primary-container', 'bg-system-primary-container'],
    ['text-system-on-surface-variant', 'bg-system-surface-container-lowest'],
  ],
  'EventRow.vue': [
    ['text-system-primary', 'bg-system-surface-container-high'],
    ['text-system-on-surface', 'bg-system-surface-container'],
    ['text-system-on-surface-variant', 'bg-system-surface-container'],
    ['text-system-on-secondary-container', 'bg-system-secondary-container'],
  ],
  'StatTile.vue': [
    ['text-system-on-surface', 'bg-system-surface-container'],
    ['text-system-on-surface-variant', 'bg-system-surface-container'],
  ],
  'OutlinedField.vue': [['text-system-on-surface', 'bg-system-surface-container-low']],
  'EffectChips.vue': [
    ['text-status-blocked', 'bg-system-surface'],
    ['text-status-blocked', 'bg-system-surface-container'],
    ['text-status-allowed', 'bg-system-surface'],
    ['text-status-allowed', 'bg-system-surface-container'],
  ],
}

// Borders that are the only boundary of a control. 3:1 (WCAG 1.4.11).
// Not listed: the `outline-variant` borders of OutlinedField and TtlChips (ADM-05,
// about 1.5:1). Both components are replaced by the web kit of #70.
const BORDER_PAIRS: Record<string, Pair[]> = {
  'EffectChips.vue': [['border-system-outline', 'bg-system-surface']],
}

function expectPairs(file: string, pairs: Pair[], threshold: number) {
  const code = source(file)
  for (const [foreground, background] of pairs) {
    // The table cannot drift from the template: both classes must be in it.
    // Not followed by "-": `bg-system-primary` must not match `bg-system-primary-container`.
    for (const className of [foreground, background])
      expect(code, `${file} uses ${className}`).toMatch(new RegExp(`${className}(?![\\w-])`))
    for (const scheme of ['light', 'dark'] as const) {
      const [fg, bg] = [hexOf(scheme, foreground), hexOf(scheme, background)]
      expect(contrast(fg, bg), `${file} ${scheme}: ${foreground} ${fg} on ${background} ${bg}`)
        .toBeGreaterThanOrEqual(threshold)
    }
  }
}

describe('shared visual kit', () => {
  it('protection card owns the French shield copy', () => {
    const card = source('ProtectionCard.vue')
    expect(card).toContain('Protection active')
    expect(card).toContain('Rejet silencieux')
    expect(card).not.toMatch(/SQLite|hors ligne|offline/i)
  })

  it('ttl chips offer the five French durations', () => {
    const chips = source('TtlChips.vue')
    for (const label of ['1h', '24h', '7j', '30j', 'Permanent'])
      expect(chips).toContain(label)
  })

  for (const [file, pairs] of Object.entries(TEXT_PAIRS)) {
    it(`${file} text reaches 4.5:1 on its background, light and dark`, () => {
      expectPairs(file, pairs, 4.5)
    })
  }

  for (const [file, pairs] of Object.entries(BORDER_PAIRS)) {
    it(`${file} control border reaches 3:1, light and dark`, () => {
      expectPairs(file, pairs, 3)
    })
  }

  it('vue templates stay on token classes', () => {
    for (const file of readdirSync(dir).filter(name => name.endsWith('.vue')))
      expect(source(file), file).not.toMatch(/#[0-9a-fA-F]{3,8}/)
  })
})
