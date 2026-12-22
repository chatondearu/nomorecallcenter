/** The stroke icon set (ADR-012): one name per `i-*` symbol of design/prototypes/brand/icons.svg. */
export const NMCC_ICON_NAMES = [
  'home',
  'list',
  'chart',
  'settings',
  'shield',
  'block',
  'check-circle',
  'call',
  'group',
  'inbox',
  'clock',
  'eye',
  'dashboard',
  'check',
  'close',
  'add',
  'more',
  'copy',
  'back',
  'chevron',
  'open',
  'error',
  'info',
] as const

export type NmccIconName = typeof NMCC_ICON_NAMES[number]

/** One name per `ill-*` symbol of the same sprite. */
export const NMCC_ILLUSTRATION_NAMES = ['calm', 'repos', 'regles', 'membres'] as const

export type NmccIllustrationName = typeof NMCC_ILLUSTRATION_NAMES[number]

/**
 * A drawing next to a visible label is hidden from assistive tech (AND-24).
 * Alone, it is an image named by `label`.
 */
export function svgA11y(label?: string) {
  return label
    ? { 'role': 'img', 'aria-label': label } as const
    : { 'aria-hidden': 'true' } as const
}
