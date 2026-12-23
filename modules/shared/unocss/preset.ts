import type { Preset } from 'unocss'
import tokens from '../../../design/tokens/md3-colors.json'
import { md3Theme, roleVar, schemeToCssVars, systemColorTheme } from './m3'

/**
 * Font stacks of the generated tokens.css, led by the family names the self-hosted
 * `@fontsource-variable` packages declare (see `css` in nuxt.config.ts).
 */
const fontFamily = {
  sans: '"Roboto Flex Variable", "Roboto Flex", Roboto, system-ui, -apple-system, "Segoe UI", sans-serif',
  mono: '"Roboto Mono Variable", "Roboto Mono", ui-monospace, "DejaVu Sans Mono", Menlo, monospace',
}

/** MD3 type roles as [weight, size, line-height]: the `--type-*` table of the generated tokens.css. */
export const typeScale: Record<string, [weight: number, size: string, leading: string]> = {
  'display-lg': [400, '3.5625rem', '4rem'],
  'display-md': [400, '2.8125rem', '3.25rem'],
  'display-sm': [400, '2.25rem', '2.75rem'],
  'headline-lg': [400, '2rem', '2.5rem'],
  'headline-md': [400, '1.75rem', '2.25rem'],
  'headline-sm': [400, '1.5rem', '2rem'],
  'title-lg': [400, '1.375rem', '1.75rem'],
  'title-md': [500, '1rem', '1.5rem'],
  'title-sm': [500, '0.875rem', '1.25rem'],
  'body-lg': [400, '1rem', '1.5rem'],
  'body-md': [400, '0.875rem', '1.25rem'],
  'body-sm': [400, '0.75rem', '1rem'],
  'label-lg': [500, '0.875rem', '1.25rem'],
  'label-md': [500, '0.75rem', '1rem'],
  'label-sm': [500, '0.6875rem', '1rem'],
}

/** Web density profile, "calm console" (ADR-009, amendment 2026-12-22). */
const density = {
  controlH: '40px',
  controlRadius: '8px',
  cardRadius: '12px',
  targetMin: '44px',
}

/** MD3 state layer: the content colour over the container, 8 % on hover and 12 % when pressed. */
function stateLayer(percent: number) {
  return `[--state-layer:color-mix(in_srgb,currentColor_${percent}%,transparent)]`
}

/** A role at partial opacity. The role variables are hex, so `bg-system-scrim/32` has no effect. */
function mix(role: string, percent: number) {
  return `[color-mix(in_srgb,${roleVar(role)}_${percent}%,transparent)]`
}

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
      fontFamily,
      borderRadius: {
        ...tokens.radius,
        control: density.controlRadius,
        card: density.cardRadius,
      },
      spacing: {
        ...tokens.spacing,
      },
      // `min-h-control`, `max-md:min-h-target`.
      minHeight: {
        control: density.controlH,
        target: density.targetMin,
      },
      // Elevation is tonal first; shadows only lift overlays (toast, dialog).
      boxShadow: {
        'elevation-3': ['0 1px 3px rgb(0 0 0 / 0.2)', '0 4px 8px 3px rgb(0 0 0 / 0.1)'],
      },
    },
    shortcuts: {
      // `text-title-lg`, `text-body-md`, ... A later `font-*` class still overrides the weight.
      ...Object.fromEntries(Object.entries(typeScale).map(([role, [weight, size, leading]]) => [
        `text-${role}`,
        `text-[length:${size}] leading-[${leading}] font-${weight}`,
      ])),
      // Numbers, prefixes and hashes: tabular figures.
      'num': 'tabular-nums',
      // Public site expression: body 16 / 24 (the default, admin, is 14 / 20 in main.css).
      'site': 'text-body-lg',
      // Expressive layer of the public landing: fluid type and page frame.
      'site-wrap': 'mx-auto w-full max-w-6xl px-md md:px-lg',
      'site-display': 'text-[length:clamp(2.75rem,6.4vw_+_0.25rem,5.5rem)] leading-none font-medium tracking-[-0.03em] text-balance',
      'site-h2': 'text-[length:clamp(1.875rem,2.2vw_+_1.2rem,3rem)] leading-[1.1] font-medium tracking-[-0.02em] text-balance',
      'site-h3': 'text-[length:1.25rem] leading-[1.75rem] font-medium',
      'site-lead': 'text-[length:clamp(1.0625rem,0.4vw_+_1rem,1.25rem)] leading-[1.55] text-pretty',
      'site-head': 'flex flex-col items-start gap-md max-w-[44rem] mb-[clamp(2rem,4vw,3.5rem)]',
      'site-split': 'grid gap-lg lg:grid-cols-[minmax(0,5fr)_minmax(0,7fr)] lg:items-start lg:gap-16',
      // A raised card on a tonal band. `dark:` is class-based in presetUno, so `light-dark()`.
      'site-lift': '[background:light-dark(var(--um3-surface-container-lowest),var(--um3-surface-container-high))]',
      'site-link': 'text-system-primary underline underline-offset-2',
      // A large call to action on a kit `Button`.
      'site-btn-lg': '!min-h-13 !px-lg !text-[length:1rem]',
      'state-layer': [
        '[background-image:linear-gradient(var(--state-layer,transparent),var(--state-layer,transparent))]',
        `hover:${stateLayer(8)}`,
        `active:${stateLayer(12)}`,
      ].join(' '),
      // MD3 disabled state: container at 12 % and content at 38 % of on-surface.
      'bg-disabled': `bg-${mix('onSurface', 12)}`,
      'border-disabled': `border-${mix('onSurface', 12)}`,
      'text-disabled': `text-${mix('onSurface', 38)}`,
      'bg-scrim': `bg-${mix('scrim', 32)}`,
      'bg-row-hover': `bg-${mix('onSurface', 4)}`,
    },
    preflights: [{ getCSS: tokenPreflight }],
  }
}
