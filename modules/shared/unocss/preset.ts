import type { Preset } from 'unocss'
import tokens from '../../../design/tokens/md3-colors.json'
import { md3Theme, roleVar, schemeToCssVars, systemColorTheme } from './m3'

function declarations(vars: Record<string, string>) {
  return Object.entries(vars).map(([name, value]) => `${name}: ${value};`).join('\n')
}

/** Role variables: light on `:root`, dark when the OS asks for it. Brand colours are fixed. */
export function tokenPreflight() {
  return `
:root {
color-scheme: light;
${declarations(schemeToCssVars(md3Theme.light))}
${declarations(schemeToCssVars(md3Theme.brand, 'brand'))}
}
@media (prefers-color-scheme: dark) {
:root {
color-scheme: dark;
${declarations(schemeToCssVars(md3Theme.dark))}
}
}
`
}

export function nmccPreset(): Preset {
  return {
    name: 'nmcc-md3',
    theme: {
      colors: {
        ...md3Theme.palettes,
        // Every role of the JSON, status and accent included: `bg-system-status-blocked-container`.
        system: systemColorTheme(md3Theme.light),
        status: {
          blocked: roleVar('statusBlocked'),
          allowed: roleVar('statusAllowed'),
          watch: roleVar('statusWatch'),
        },
        brand: Object.fromEntries(
          Object.keys(md3Theme.brand).map(name => [name, `var(--brand-${name})`]),
        ),
      },
      borderRadius: tokens.radius,
      spacing: {
        ...tokens.spacing,
      },
    },
    preflights: [{ getCSS: tokenPreflight }],
  }
}
