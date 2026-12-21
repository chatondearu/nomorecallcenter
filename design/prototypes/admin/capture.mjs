#!/usr/bin/env node
/**
 * Captures of the admin prototype pages (design audit phase 2, step 1).
 *
 *   pnpm install
 *   node design/prototypes/admin/capture.mjs
 *
 * Every state of every page (read from the state switch of the page), at 1440 and 375,
 * light and dark, into design/shots/prototypes/admin/ (git-ignored). Also prints what a
 * capture cannot show: script errors, horizontal overflow, and controls under 44 px at 375.
 */
import fs from 'node:fs/promises'
import path from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'
import { launchBrowser } from '../../../scripts/playwright-browser.mjs'

const here = path.dirname(fileURLToPath(import.meta.url))
const out = path.resolve(here, '..', '..', 'shots', 'prototypes', 'admin')
const pages = (await fs.readdir(here)).filter(file => file.endsWith('.html')).sort()
const WIDTHS = [1440, 375]
const THEMES = ['light', 'dark']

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
      const url = pathToFileURL(path.join(here, file)).href
      current = file
      await page.goto(url, { waitUntil: 'load' })
      const states = await page.evaluate(() => [...document.querySelectorAll('#states [data-go]')].map(chip => chip.dataset.go))

      for (const state of states.length ? states : ['']) {
        current = `${file}${state ? `#${state}` : ''} ${theme} w${width}`
        if (state) {
          // A fresh load per state: no state leaks from the previous one.
          await page.goto('about:blank')
          await page.goto(`${url}#${state}`, { waitUntil: 'load' })
        }
        const name = [file.replace('.html', ''), state, theme, `w${width}`].filter(Boolean).join('-')
        await page.screenshot({ path: path.join(out, `${name}.png`), fullPage: true })

        const found = await page.evaluate((narrow) => {
          const list = []
          if (document.documentElement.scrollWidth > window.innerWidth)
            list.push(`horizontal overflow: ${document.documentElement.scrollWidth} px`)
          if (narrow) {
            // The prototype strip is scaffolding; only the page itself is measured.
            for (const el of document.querySelectorAll('.shell a, .shell button, .shell select, .shell input, dialog[open] button, .toast button, main.states button, main.states input')) {
              const box = el.getBoundingClientRect()
              if (box.height > 0 && box.height < 44 && !el.classList.contains('link'))
                list.push(`target ${Math.round(box.height)} px: ${el.tagName.toLowerCase()} "${(el.getAttribute('aria-label') || el.textContent || el.name).trim().slice(0, 40)}"`)
            }
          }
          return [...new Set(list)]
        }, width < 768)
        problems.push(...found.map(text => `${current}: ${text}`))
      }
    }
    await context.close()
  }
}

await browser.close()
console.log(`[capture] ${path.relative(process.cwd(), out)}`)
console.log(problems.length ? problems.join('\n') : '[capture] no script error, no overflow, no small target')
