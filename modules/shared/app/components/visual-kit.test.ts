// @vitest-environment happy-dom
import { readdirSync, readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { flushPromises, mount } from '@vue/test-utils'
import { afterEach, describe, expect, it, vi } from 'vitest'
import contract from '../../../../design/tokens/component-roles.json'
import { md3Theme, toKebab } from '../../unocss/m3'
import { useToast } from '../composables/useToast'
import Button from './Button.vue'
import CopyField from './CopyField.vue'
import Dialog from './Dialog.vue'
import Field from './Field.vue'
import ProtectionCard from './ProtectionCard.vue'
import Toast from './Toast.vue'

const dir = dirname(fileURLToPath(import.meta.url))
const vueFiles = readdirSync(dir).filter(name => name.endsWith('.vue'))

// Brand marks, icons and illustrations paint no text role: brand.test.ts covers them.
const BRAND_FILES = [
  'BrandLogo.vue',
  'BrandMark.vue',
  'NmccIcon.vue',
  'NmccIconSprite.vue',
  'NmccIllustration.vue',
  'ProtectionLight.vue',
]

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

// The component paints no background there: the pair is checked against the surface it sits on.
const PAGE = 'page'

type Pair = [foreground: string, background: string, where?: typeof PAGE]

// The cross-platform components: their roles are declared once, for both platforms (ADR-013).
type ContractEntry = keyof typeof contract

function roleClass(prefix: 'text' | 'bg' | 'border', role: string) {
  return `${prefix}-system-${toKebab(role)}`
}

/** A transparent component is read against the surface it sits on. */
function textPair(entry: ContractEntry): Pair {
  const { content, container } = contract[entry]
  return container
    ? [roleClass('text', content), roleClass('bg', container)]
    : [roleClass('text', content), 'bg-system-surface', PAGE]
}

const BUTTON_VARIANTS = {
  'filled': textPair('button.filled'),
  'tonal': textPair('button.tonal'),
  'outlined': ['text-system-primary', 'bg-system-surface', PAGE],
  'text': ['text-system-primary', 'bg-system-surface', PAGE],
  'danger': ['text-system-on-error', 'bg-system-error'],
  'danger-text': ['text-system-error', 'bg-system-surface', PAGE],
} satisfies Record<string, Pair>

const STATUS_TONES: Pair[] = [
  ['text-system-on-surface-variant', 'bg-system-surface-container-highest'],
  ['text-system-on-status-blocked-container', 'bg-system-status-blocked-container'],
  ['text-system-on-status-allowed-container', 'bg-system-status-allowed-container'],
  ['text-system-on-status-watch-container', 'bg-system-status-watch-container'],
  ['text-system-on-tertiary-container', 'bg-system-tertiary-container'],
]

// Text painted by each component, as (text class, background class). 4.5:1.
const TEXT_PAIRS: Record<string, Pair[]> = {
  // The password visibility icon; the fields are Field.vue.
  'AccountFields.vue': [['text-system-on-surface-variant', 'bg-system-surface', PAGE]],
  'Banner.vue': [
    ['text-system-on-secondary-container', 'bg-system-secondary-container'],
    textPair('banner.watch'),
    textPair('banner.error'),
  ],
  'Button.vue': [
    ...Object.values(BUTTON_VARIANTS),
    // The cancel action of a dialog.
    ['text-system-primary', 'bg-system-surface-container-high', PAGE],
  ],
  'Chip.vue': [
    textPair('chip.selected'),
    textPair('chip.unselected'),
  ],
  'CopyField.vue': [
    ['text-system-on-surface', 'bg-system-surface-container'],
    ['text-system-on-surface-variant', 'bg-system-surface', PAGE],
    ['text-system-error', 'bg-system-surface', PAGE],
  ],
  'DataTable.vue': [
    ['text-system-on-surface', 'bg-system-surface'],
    ['text-system-on-surface-variant', 'bg-system-surface'],
  ],
  'Dialog.vue': [
    ['text-system-on-surface', 'bg-system-surface-container-high'],
    ['text-system-on-surface-variant', 'bg-system-surface-container-high'],
  ],
  'EmptyState.vue': [
    ['text-system-on-surface', 'bg-system-surface', PAGE],
    ['text-system-on-surface-variant', 'bg-system-surface', PAGE],
  ],
  'EventRow.vue': [
    ['text-system-on-surface', 'bg-system-surface'],
    ['text-system-on-surface-variant', 'bg-system-surface'],
    ...STATUS_TONES,
  ],
  'Field.vue': [
    ['text-system-on-surface', 'bg-system-surface-container-lowest'],
    // Placeholder.
    ['text-system-on-surface-variant', 'bg-system-surface-container-lowest'],
    // Read-only value.
    ['text-system-on-surface', 'bg-system-surface-container'],
    // Label, supporting text and error text.
    ['text-system-on-surface', 'bg-system-surface', PAGE],
    ['text-system-on-surface-variant', 'bg-system-surface', PAGE],
    ['text-system-error', 'bg-system-surface', PAGE],
  ],
  'NavItem.vue': [
    ['text-system-on-secondary-container', 'bg-system-secondary-container'],
    // On the navigation rail of the admin shell.
    ['text-system-on-surface-variant', 'bg-system-surface-container-low', PAGE],
  ],
  'PageHeader.vue': [
    ['text-system-on-surface', 'bg-system-surface', PAGE],
    ['text-system-on-surface-variant', 'bg-system-surface', PAGE],
  ],
  'ProtectionCard.vue': [
    ['text-system-on-primary', 'bg-system-primary'],
    ['text-system-on-error-container', 'bg-system-error-container'],
    // The action button, repainted by the card: active, then inactive.
    ['text-system-primary', 'bg-system-on-primary'],
    ['text-system-on-error', 'bg-system-error'],
  ],
  'StatTile.vue': [
    ['text-system-on-surface', 'bg-system-surface-container'],
    ['text-system-on-surface-variant', 'bg-system-surface-container'],
  ],
  'StatusPill.vue': STATUS_TONES,
  'Tabs.vue': [
    ['text-system-on-surface-variant', 'bg-system-surface', PAGE],
    ['text-system-primary', 'bg-system-surface', PAGE],
  ],
  'Toast.vue': [
    ['text-system-inverse-on-surface', 'bg-system-inverse-surface'],
    // Undo action.
    ['text-system-inverse-primary', 'bg-system-inverse-surface'],
  ],
}

// Borders that are the only boundary of a control. 3:1 (WCAG 1.4.11, ADM-05).
const BORDER_PAIRS: Record<string, Pair[]> = {
  'Button.vue': [['border-system-outline', 'bg-system-surface', PAGE]],
  'Chip.vue': [[roleClass('border', contract['chip.unselected'].outline), 'bg-system-surface', PAGE]],
  'Field.vue': [
    ['border-system-outline', 'bg-system-surface-container-lowest'],
    ['border-system-outline', 'bg-system-surface', PAGE],
    ['border-system-error', 'bg-system-surface-container-lowest'],
  ],
}

function expectPairs(file: string, pairs: Pair[], threshold: number) {
  const code = source(file)
  for (const [foreground, background, where] of pairs) {
    // The table cannot drift from the template: the classes it paints must be in it.
    // Not followed by "-": `bg-system-primary` must not match `bg-system-primary-container`.
    for (const className of where === PAGE ? [foreground] : [foreground, background])
      expect(code, `${file} uses ${className}`).toMatch(new RegExp(`${className}(?![\\w-])`))
    for (const scheme of ['light', 'dark'] as const) {
      const [fg, bg] = [hexOf(scheme, foreground), hexOf(scheme, background)]
      expect(contrast(fg, bg), `${file} ${scheme}: ${foreground} ${fg} on ${background} ${bg}`)
        .toBeGreaterThanOrEqual(threshold)
    }
  }
}

describe('shared visual kit: roles', () => {
  it('every component declares its role pairs', () => {
    expect([...Object.keys(TEXT_PAIRS), ...BRAND_FILES].sort()).toEqual([...vueFiles].sort())
  })

  it('every contract entry reads at 4.5:1, its outline at 3:1, light and dark', () => {
    for (const [entry, { container, content, outline }] of Object.entries(contract)) {
      for (const scheme of ['light', 'dark'] as const) {
        const roles = md3Theme[scheme]
        const background = roles[container ?? 'surface']!
        expect(contrast(roles[content]!, background), `${entry} ${scheme} content`).toBeGreaterThanOrEqual(4.5)
        if (outline)
          expect(contrast(roles[outline]!, background), `${entry} ${scheme} outline`).toBeGreaterThanOrEqual(3)
      }
    }
  })

  it('controls reach the 44 px touch target below md', () => {
    for (const file of ['Button.vue', 'Chip.vue', 'Field.vue', 'NavItem.vue'])
      expect(source(file), file).toContain('max-md:min-h-target')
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

  it('templates use role classes only: no hex, no static palette class', () => {
    for (const file of vueFiles) {
      expect(source(file), file).not.toMatch(/#[0-9a-fA-F]{3,8}\b/)
      // `text-primary`, `bg-error`, `border-primary-40`: only `*-system-*` follows the theme.
      expect(source(file), file)
        .not.toMatch(/\b(?:text|bg|border|outline|ring|fill|stroke|decoration)-(?:primary|secondary|tertiary|error|neutral)(?![a-z])/)
    }
  })

  it('protection card owns the French shield copy', () => {
    const card = source('ProtectionCard.vue')
    expect(card).toContain('Protection active')
    expect(card).toContain('Protection inactive')
    expect(card).toContain('Rejet silencieux')
    expect(card).not.toMatch(/SQLite|hors ligne|offline/i)
  })
})

describe('shared visual kit: behaviour', () => {
  afterEach(() => {
    document.body.innerHTML = ''
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
  })

  for (const [variant, [foreground, background, where]] of Object.entries(BUTTON_VARIANTS)) {
    it(`Button ${variant} renders its role pair`, () => {
      const button = mount(Button, { props: { variant: variant as keyof typeof BUTTON_VARIANTS } })
      expect(button.classes()).toContain(foreground)
      if (where !== PAGE)
        expect(button.classes()).toContain(background)
    })
  }

  it('Button carries one border colour: the outline when outlined, transparent otherwise', () => {
    // Both classes have the same specificity, so the stylesheet order would pick the winner.
    for (const variant of Object.keys(BUTTON_VARIANTS) as (keyof typeof BUTTON_VARIANTS)[]) {
      const classes = mount(Button, { props: { variant } }).classes()
      expect(classes.includes('border-system-outline'), variant).toBe(variant === 'outlined')
      expect(classes.includes('border-transparent'), variant).toBe(variant !== 'outlined')
    }
  })

  it('ProtectionCard repaints its action: on-primary when active, error when inactive', async () => {
    const card = mount(ProtectionCard, { slots: { action: '<button>Activer le filtrage</button>' } })
    const wrapper = () => card.get('button').element.parentElement!.className
    expect(wrapper()).toContain('!bg-system-on-primary')
    expect(wrapper()).not.toContain('!bg-system-error')
    await card.setProps({ active: false })
    expect(wrapper()).toContain('!bg-system-error')
    expect(wrapper()).not.toContain('!bg-system-on-primary')
  })

  it('Button is a link with href, and ignores activation while busy', async () => {
    const link = mount(Button, { props: { href: 'https://example.org' } })
    expect(link.element.tagName).toBe('A')
    expect(link.attributes('type')).toBeUndefined()

    const onClick = vi.fn()
    const busy = mount(Button, { props: { busy: true }, attrs: { onClick } })
    expect(busy.attributes('aria-busy')).toBe('true')
    await busy.trigger('click')
    expect(onClick).not.toHaveBeenCalled()
  })

  it('Field ties supporting text, then the error, to the input', async () => {
    const field = mount(Field, {
      props: { label: 'Mot de passe', modelValue: '', supportingText: 'Huit caractères au moins.' },
    })
    const input = field.get('input')
    expect(field.get('label').attributes('for')).toBe(input.attributes('id'))
    expect(input.attributes('aria-invalid')).toBeUndefined()
    const described = () => field.get(`[id="${input.attributes('aria-describedby')}"]`).text()
    expect(described()).toBe('Huit caractères au moins.')

    await field.setProps({ error: 'Adresse e-mail ou mot de passe incorrect.' })
    expect(input.attributes('aria-invalid')).toBe('true')
    expect(described()).toBe('Adresse e-mail ou mot de passe incorrect.')
  })

  it('Field can be invalid for a message shown by another field', () => {
    const input = mount(Field, { props: { label: 'Adresse e-mail', modelValue: '', invalidBy: 'login-error' } }).get('input')
    expect(input.attributes('aria-invalid')).toBe('true')
    expect(input.attributes('aria-describedby')).toBe('login-error')
  })

  it('Field keeps a string model for a number input', async () => {
    // The invitation form calls `.trim()` on it; a native v-model would cast to a number.
    const field = mount(Field, { props: { label: 'Expire dans (jours)', type: 'number', modelValue: '7' } })
    await field.get('input').setValue('14')
    expect(field.emitted('update:modelValue')).toEqual([['14']])
  })

  it('CopyField announces success, and the manual fallback on failure', async () => {
    const writeText = vi.fn().mockResolvedValueOnce(undefined).mockRejectedValueOnce(new Error('denied'))
    vi.stubGlobal('navigator', { clipboard: { writeText } })
    const field = mount(CopyField, {
      props: { label: 'Adresse de l’instance', value: 'https://appels.example.org', copiedText: 'Adresse copiée.' },
    })
    const status = field.get('[role="status"]')
    expect(status.text()).toBe('')

    await field.get('button').trigger('click')
    await flushPromises()
    expect(writeText).toHaveBeenCalledWith('https://appels.example.org')
    expect(status.text()).toBe('Adresse copiée.')

    await field.get('button').trigger('click')
    await flushPromises()
    expect(status.text()).toContain('copiez-le à la main')
  })

  it('Dialog is labelled by its title and its confirm button is the verb passed in', async () => {
    const dialog = mount(Dialog, {
      props: { open: true, title: 'Bloquer +33 1 99… pour tous les membres ?', confirmLabel: 'Approuver et bloquer' },
      slots: { default: 'Les numéros qui commencent par +33 1 99 seront rejetés en silence.' },
      attachTo: document.body,
    })
    await flushPromises()

    const content = document.body.querySelector('[role="dialog"]')!
    expect(document.getElementById(content.getAttribute('aria-labelledby')!)!.textContent)
      .toContain('Bloquer +33 1 99…')
    expect(document.getElementById(content.getAttribute('aria-describedby')!)!.textContent)
      .toContain('rejetés en silence')

    const buttons = Array.from(content.querySelectorAll('button'))
    expect(buttons.map(button => button.textContent!.trim())).toEqual(['Annuler', 'Approuver et bloquer'])
    buttons[1]!.click()
    expect(dialog.emitted('confirm')).toHaveLength(1)
    // Confirming leaves the dialog open for the caller; cancelling closes it.
    expect(dialog.emitted('update:open')).toBeUndefined()
    buttons[0]!.click()
    expect(dialog.emitted('update:open')).toEqual([[false]])
    dialog.unmount()
  })

  for (const busy of [true, false]) {
    it(`Dialog ${busy ? 'blocks' : 'allows'} cancel, Escape and outside clicks when ${busy ? '' : 'not '}busy`, async () => {
      // The parent follows `update:open`, so that the dialog can be opened again.
      const dialog = mount(Dialog, {
        props: {
          'open': true,
          busy,
          'title': 'Révoquer ?',
          'confirmLabel': 'Révoquer',
          'onUpdate:open': (open: boolean) => dialog.setProps({ open }),
        },
        attachTo: document.body,
      })
      await flushPromises()
      // Outside clicks are only listened to one tick after the dialog opens.
      await new Promise(resolve => setTimeout(resolve))
      const closes = () => dialog.emitted('update:open')?.length ?? 0

      const cancel = Array.from(document.body.querySelectorAll('button'))
        .find(button => button.textContent!.trim() === 'Annuler')!
      cancel.click()
      expect(closes()).toBe(busy ? 0 : 1)

      await dialog.setProps({ open: true })
      document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true, cancelable: true }))
      await flushPromises()
      expect(closes()).toBe(busy ? 0 : 2)

      await dialog.setProps({ open: true })
      await new Promise(resolve => setTimeout(resolve))
      document.body.dispatchEvent(new PointerEvent('pointerdown', { bubbles: true }))
      await flushPromises()
      expect(closes()).toBe(busy ? 0 : 3)
      dialog.unmount()
    })
  }

  it('Toast shows the text and runs undo once', async () => {
    const toast = mount(Toast, { attachTo: document.body })
    const undo = vi.fn()
    useToast().show({ text: '+33 1 99 ajouté à la liste partagée', undo })
    await flushPromises()
    expect(document.body.textContent).toContain('+33 1 99 ajouté à la liste partagée')

    const action = Array.from(document.body.querySelectorAll('button'))
      .find(button => button.textContent!.trim() === 'Annuler')!
    action.click()
    await flushPromises()
    expect(undo).toHaveBeenCalledTimes(1)
    expect(useToast().toasts.value).toHaveLength(0)
    toast.unmount()
  })
})
