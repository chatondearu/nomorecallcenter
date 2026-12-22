#!/usr/bin/env node
/**
 * Copies the symbols of brand/icons.svg into the prototype pages that inline them.
 *
 *   node design/prototypes/brand/sync-symbols.mjs
 *
 * A page keeps its own <svg hidden> block (one self-contained file per page). Every
 * <symbol id="x"> found there is replaced by the sprite's symbol of the same id. To use
 * a new symbol on a page, add an empty <symbol id="x"></symbol> line and run this.
 * site/ is left alone.
 */
import fs from 'node:fs/promises'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const here = path.dirname(fileURLToPath(import.meta.url))
const root = path.resolve(here, '..')
const SYMBOL = /<symbol id="([\w-]+)"[^>]*>[\s\S]*?<\/symbol>/g

const sprite = new Map()
for (const [symbol, id] of (await fs.readFile(path.join(here, 'icons.svg'), 'utf8')).matchAll(SYMBOL))
  sprite.set(id, symbol)

const pages = ['index.html']
for (const dir of ['android', 'admin', 'brand']) {
  for (const file of (await fs.readdir(path.join(root, dir))).sort()) {
    if (file.endsWith('.html'))
      pages.push(`${dir}/${file}`)
  }
}

const unknown = new Set()
for (const page of pages) {
  const file = path.join(root, page)
  const before = await fs.readFile(file, 'utf8')
  const after = before.replace(SYMBOL, (symbol, id) => {
    if (!sprite.has(id))
      unknown.add(`${page}: ${id}`)
    return sprite.get(id) ?? symbol
  })
  if (after !== before) {
    await fs.writeFile(file, after)
    console.log(`[sync] ${page}`)
  }
}
if (unknown.size) {
  console.error(`[sync] not in icons.svg:\n${[...unknown].join('\n')}`)
  process.exitCode = 1
}
