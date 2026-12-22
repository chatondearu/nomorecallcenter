import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { describe, expect, it } from 'vitest'
import tokens from '../../../../design/tokens/md3-colors.json'
import { NMCC_ICON_NAMES, NMCC_ILLUSTRATION_NAMES, svgA11y } from '../utils/brand'

const dir = dirname(fileURLToPath(import.meta.url))
const root = join(dir, '..', '..', '..', '..')
const brandDir = join(root, 'design', 'prototypes', 'brand')

function read(...path: string[]) {
  return readFileSync(join(...path), 'utf8')
}

// The source sprite: id -> whole <symbol> and its content. One symbol per line.
const source = new Map(
  [...read(brandDir, 'icons.svg').matchAll(/<symbol id="([\w-]+)"[^>]*>(.*)<\/symbol>/g)]
    .map(([symbol, id, body]) => [id!, { symbol, body: body! }]),
)

function idsOf(prefix: string) {
  return [...source.keys()].filter(id => id.startsWith(prefix)).map(id => id.slice(prefix.length))
}

describe('brand pieces', () => {
  it('every icon name is a symbol of the source sprite, and the reverse', () => {
    expect(NMCC_ICON_NAMES).toHaveLength(23)
    expect([...NMCC_ICON_NAMES]).toEqual(idsOf('i-'))
  })

  it('the product sprite holds the 23 source symbols, unchanged', () => {
    const sprite = read(dir, 'NmccIconSprite.vue')
    expect(sprite.match(/<symbol /g)).toHaveLength(NMCC_ICON_NAMES.length)
    for (const name of NMCC_ICON_NAMES)
      expect(sprite, name).toContain(source.get(`i-${name}`)!.symbol)
  })

  it('the icon is hidden without a label and an image with one', () => {
    expect(svgA11y()).toEqual({ 'aria-hidden': 'true' })
    expect(svgA11y('Fermer')).toEqual({ 'role': 'img', 'aria-label': 'Fermer' })
    expect(read(dir, 'NmccIcon.vue')).toContain('v-bind="svgA11y(label)"')
  })

  it('the four illustrations are the source scenes, unchanged', () => {
    expect([...NMCC_ILLUSTRATION_NAMES]).toEqual(idsOf('ill-'))
    const scenes = read(dir, 'NmccIllustration.vue')
    for (const name of NMCC_ILLUSTRATION_NAMES)
      expect(scenes, name).toContain(source.get(`ill-${name}`)!.body)
  })

  it('both favicons are the small mark', () => {
    const mark = read(brandDir, 'mark-small.svg')
    for (const app of ['app', 'admin'])
      expect(read(root, 'modules', app, 'public', 'favicon.svg'), app).toBe(mark)
  })

  it('the Android launcher layers only use the fixed brand colours', () => {
    const res = join(root, 'android', 'app', 'src', 'main', 'res')
    const brand = Object.values(tokens.brand)
    for (const file of ['values/ic_launcher_background.xml', 'drawable/ic_launcher_foreground.xml']) {
      const colours = read(res, file).match(/#[0-9a-f]{6}\b/gi) ?? []
      expect(colours.length, file).toBeGreaterThan(0)
      for (const colour of colours)
        expect(brand, `${file} ${colour}`).toContain(colour.toLowerCase())
    }
  })
})
