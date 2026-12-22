#!/usr/bin/env node
/**
 * Captures for the brand pass (hub, brand sheet, Android and admin prototype pages).
 *
 *   pnpm install
 *   node design/prototypes/brand/capture.mjs              # everything
 *   node design/prototypes/brand/capture.mjs brand/brand  # only pages whose path contains the text
 *   node design/prototypes/brand/capture.mjs tiles        # plus 1200 px slices of each page
 *
 * Widths 375 / 412 / 1440, light and dark, full page, into design/shots/prototypes/brand/
 * (git-ignored). Admin pages are captured in every state of their state switch. Also prints
 * what a capture cannot show: script errors, missing <use> targets, horizontal overflow.
 */
import fs from 'node:fs/promises'
import path from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'
import { launchBrowser } from '../../../scripts/playwright-browser.mjs'

const here = path.dirname(fileURLToPath(import.meta.url))
const root = path.resolve(here, '..')
const out = path.resolve(root, '..', 'shots', 'prototypes', 'brand')
const args = process.argv.slice(2)
const tiles = args.includes('tiles')
const only = args.find(arg => arg !== 'tiles') || ''
const WIDTHS = [375, 412, 1440]
const THEMES = ['light', 'dark']

const pages = 'index.html'.includes(only) ? ['index.html'] : []
for (const dir of ['brand', 'android', 'admin']) {
  for (const file of (await fs.readdir(path.join(root, dir))).sort()) {
    if (file.endsWith('.html') && `${dir}/${file}`.includes(only))
      pages.push(`${dir}/${file}`)
  }
}

await fs.mkdir(out, { recursive: true })
const browser = await launchBrowser()
const problems = []

for (const theme of THEMES) {
  for (const width of WIDTHS) {
    const context = await browser.newContext({ colorScheme: theme, viewport: { width, height: 900 } })
    const page = await context.newPage()
    let current = ''
    page.on('pageerror', error => problems.push(`${current}: script error: ${error.message}`))

    for (const file of pages) {
      const url = pathToFileURL(path.join(root, file)).href
      current = `${file} ${theme} w${width}`
      await page.goto(url, { waitUntil: 'load' })
      const states = await page.evaluate(() => [...document.querySelectorAll('#states [data-go]')].map(chip => chip.dataset.go))

      for (const state of states.length ? states : ['']) {
        current = `${file}${state ? `#${state}` : ''} ${theme} w${width}`
        if (state) {
          await page.goto('about:blank')
          await page.goto(`${url}#${state}`, { waitUntil: 'load' })
        }
        const name = [file.replace('.html', '').replace('/', '-'), state, theme, `w${width}`].filter(Boolean).join('-')
        await page.screenshot({ path: path.join(out, `${name}.png`), fullPage: true })
        if (tiles) {
          // A tall page is unreadable as one image: also cut it into 1200 px slices.
          const height = await page.evaluate(() => document.documentElement.scrollHeight)
          for (let y = 0, i = 1; y < height; y += 1200, i++)
            await page.screenshot({ path: path.join(out, `${name}-t${i}.png`), fullPage: true, clip: { x: 0, y, width, height: Math.min(1200, height - y) } })
        }

        const found = await page.evaluate(() => {
          const list = []
          if (document.documentElement.scrollWidth > window.innerWidth)
            list.push(`horizontal overflow: ${document.documentElement.scrollWidth} px`)
          for (const use of document.querySelectorAll('use')) {
            const id = use.getAttribute('href')
            if (id?.startsWith('#') && !document.getElementById(id.slice(1)))
              list.push(`missing symbol ${id}`)
          }
          return [...new Set(list)]
        })
        problems.push(...found.map(text => `${current}: ${text}`))
      }
    }
    await context.close()
  }
}

await browser.close()
console.log(`[capture] ${pages.length} pages -> ${path.relative(process.cwd(), out)}`)
console.log(problems.length ? problems.join('\n') : '[capture] no script error, no missing symbol, no overflow')
