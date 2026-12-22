#!/usr/bin/env node
/**
 * UI parity, layer 2, web side (ADR-013): computed colours of the specimen page against
 * design/tokens/component-roles.json. The Android side is ComponentParityTest.kt.
 */
import fs from 'node:fs/promises'
import path from 'node:path'
import process from 'node:process'
import { launchBrowser } from './playwright-browser.mjs'
import { root, startAdmin } from './ui-parity-admin.mjs'

const readJson = async file => JSON.parse(await fs.readFile(path.join(root, file), 'utf8'))
const contract = await readJson('design/tokens/component-roles.json')
const tokens = await readJson('design/tokens/md3-colors.json')

const admin = await startAdmin({ NMCC_UI_PARITY: '1' })
const browser = await launchBrowser()
const problems = []

try {
  for (const theme of ['light', 'dark']) {
    const context = await browser.newContext({ colorScheme: theme })
    const page = await context.newPage()
    page.on('pageerror', error => problems.push(`web ${theme}: script error: ${error.message}`))
    await page.goto(`${admin.base}/__parity`, { waitUntil: 'networkidle' })

    for (const [entry, spec] of Object.entries(contract)) {
      const found = await page.locator(`[data-parity="${entry}"]`).evaluate((el) => {
        const hex = (color) => {
          const [r, g, b, a = 1] = color.match(/[\d.]+/g).map(Number)
          return a === 0 ? 'none' : `#${[r, g, b].map(v => v.toString(16).padStart(2, '0')).join('')}`
        }
        const style = getComputedStyle(el)
        return {
          container: hex(style.backgroundColor),
          content: hex(style.color),
          outline: style.borderTopWidth === '0px' ? 'none' : hex(style.borderTopColor),
        }
      })

      for (const part of ['container', 'content', 'outline']) {
        const role = spec[part]
        const expected = role ? tokens[theme][role] : 'none'
        if (found[part] !== expected)
          problems.push(`web ${theme} ${entry} ${part}: expected ${role ?? 'transparent'} ${expected}, found ${found[part]}`)
      }
    }
    await context.close()
  }
}
finally {
  await browser.close()
  admin.stop()
}

console.log(problems.length ? problems.join('\n') : `[ui-parity] web: ${Object.keys(contract).length} components match the contract, light and dark`)
process.exit(problems.length ? 1 : 0)
