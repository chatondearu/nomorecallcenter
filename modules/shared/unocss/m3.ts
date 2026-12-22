import type { TonalPalette } from '@material/material-color-utilities'
import {
  argbFromHex,
  Hct,
  hexFromArgb,
  SchemeTonalSpot,
} from '@material/material-color-utilities'
import tokens from '../../../design/tokens/md3-colors.json'

type UnoPalette = Record<string, string> & { DEFAULT: string }

/** Role name (camelCase) to hex. */
type Roles = Record<string, string>

export interface Md3Theme {
  seed: string
  light: Roles
  dark: Roles
  brand: Roles
  palettes: Record<string, UnoPalette>
}

// Palettes whose DEFAULT alias (`bg-primary`, `text-error`) is the role of the same name.
const rolePalettes = ['primary', 'secondary', 'tertiary', 'error'] as const

export function toKebab(token: string) {
  return token.replace(/([a-z])([A-Z])/g, '$1-$2').toLowerCase()
}

export function roleVar(role: string) {
  return `var(--um3-${toKebab(role)})`
}

function tonalScaleToUnoPalette(scale: TonalPalette, role?: string): UnoPalette {
  const tones = [0, 10, 20, 30, 40, 50, 60, 70, 80, 90, 95, 98, 99, 100]
  const hexs = Object.fromEntries(
    tones.map(tone => [tone, hexFromArgb(scale.tone(tone))]),
  ) as Record<string, string>

  return {
    // The role variable follows the dark scheme; a fixed tone 40 would not.
    DEFAULT: role ? roleVar(role) : hexs[40]!,
    ...hexs,
  }
}

/**
 * Roles come from the generated JSON (design/tokens/generate.mjs), the same values
 * Android gets. Only the static tonal palettes are computed here.
 */
function buildTheme(): Md3Theme {
  const scheme = new SchemeTonalSpot(Hct.fromInt(argbFromHex(tokens.seed)), false, 0)

  return {
    seed: tokens.seed,
    light: tokens.light,
    dark: tokens.dark,
    brand: tokens.brand,
    palettes: {
      ...Object.fromEntries(rolePalettes.map(name => [
        name,
        tonalScaleToUnoPalette(scheme[`${name}Palette`], name),
      ])),
      neutral: tonalScaleToUnoPalette(scheme.neutralPalette),
    },
  }
}

export const md3Theme = buildTheme()

export function schemeToCssVars(scheme: Roles, prefix = 'um3'): Record<string, string> {
  return Object.fromEntries(
    Object.entries(scheme).map(([key, value]) => [`--${prefix}-${toKebab(key)}`, value]),
  )
}

/** `system-on-primary` style aliases, one per role, resolved by the CSS variables. */
export function systemColorTheme(scheme: Roles) {
  return Object.fromEntries(
    Object.keys(scheme).map(key => [toKebab(key), roleVar(key)]),
  )
}
