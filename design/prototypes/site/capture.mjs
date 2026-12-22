#!/usr/bin/env node
/**
 * Captures of the site prototype pages, and the app screens the landing embeds.
 *
 *   pnpm install
 *   node design/prototypes/site/capture.mjs            # pages, into design/shots/prototypes/site/ (git-ignored)
 *   node design/prototypes/site/capture.mjs --screens  # first refresh site/assets/screens/*.png
 *
 * --screens shoots one `.device` of an Android prototype page per entry of SCREENS, light and dark,
 * so the phone mockups of the landing show the real prototype screens (no iframe, no redrawn UI).
 * Run it again whenever an Android prototype page listed in SCREENS changes.
 *
 * Pages: every state of every page at 375 / 768 / 1440, light and dark, full page, plus the first
 * viewport of the landing (what a visitor sees before scrolling). Motion is reduced so a capture
 * never lands mid-animation. Also prints what a capture cannot show: script errors, broken images,
 * horizontal overflow, text under 4.5:1 on a plain background, and controls under 44 px at 375.
 */
import fs from 'node:fs/promises'
import path from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'
import { launchBrowser } from '../../../scripts/playwright-browser.mjs'

const here = path.dirname(fileURLToPath(import.meta.url))
const android = path.resolve(here, '..', 'android')
const screensOut = path.join(here, 'assets', 'screens')
const out = path.resolve(here, '..', '..', 'shots', 'prototypes', 'site')
const WIDTHS = [1440, 768, 375]
const THEMES = ['light', 'dark']

// name → Android prototype page and the index of the `.device` (state) to shoot.
const SCREENS = {
  'home': ['02-home.html', 0],
  'home-contacts': ['02-home.html', 3],
  'journal': ['03-journal.html', 0],
  'rules': ['04-rules.html', 0],
  'stats': ['06-stats.html', 0],
}

const browser = await launchBrowser()
const problems = []

if (process.argv.includes('--screens')) {
  await fs.mkdir(screensOut, { recursive: true })
  for (const theme of THEMES) {
    const context = await browser.newContext({ colorScheme: theme, deviceScaleFactor: 2, viewport: { width: 1600, height: 1100 } })
    const page = await context.newPage()
    for (const [name, [file, index]] of Object.entries(SCREENS)) {
      await page.goto(pathToFileURL(path.join(android, file)).href, { waitUntil: 'load' })
      // The mockup of the landing draws the bezel and the corners: shoot the bare screen.
      await page.addStyleTag({ content: '.device { border: 0 !important; border-radius: 0 !important }' })
      await page.locator('.device').nth(index).screenshot({ path: path.join(screensOut, `${name}-${theme}.png`) })
    }
    await context.close()
  }
  console.log(`[capture] screens: ${path.relative(process.cwd(), screensOut)}`)
}

await fs.mkdir(out, { recursive: true })
const pages = (await fs.readdir(here)).filter(file => file.endsWith('.html')).sort()

for (const theme of THEMES) {
  for (const width of WIDTHS) {
    const context = await browser.newContext({ colorScheme: theme, reducedMotion: 'reduce', viewport: { width, height: 900 } })
    const page = await context.newPage()
    let current = ''
    page.on('pageerror', error => problems.push(`${current}: script error: ${error.message}`))

    for (const file of pages) {
      const url = pathToFileURL(path.join(here, file)).href
      current = file
      await page.goto(url, { waitUntil: 'load' })
      const states = await page.evaluate(() => [...document.querySelectorAll('#states [data-state]')].map(tab => tab.dataset.state))

      for (const state of states.length ? states : ['']) {
        current = `${file}${state ? `#${state}` : ''} ${theme} w${width}`
        if (state) {
          // A fresh load per state: no state leaks from the previous one.
          await page.goto('about:blank')
          await page.goto(`${url}#${state}`, { waitUntil: 'load' })
        }
        const name = [file.replace('.html', ''), state, theme, `w${width}`].filter(Boolean).join('-')
        // A full-page shot does not scroll, so lazy images would stay blank: load the shown ones now.
        await page.evaluate(() => Promise.all([...document.images].filter(img => img.offsetParent).map((img) => {
          img.loading = 'eager'
          return img.decode().catch(() => {})
        })))
        if (!state && file.startsWith('01-'))
          await page.screenshot({ path: path.join(out, `${name}-fold.png`) })
        await page.screenshot({ path: path.join(out, `${name}.png`), fullPage: true })

        const found = await page.evaluate((narrow) => {
          const list = []
          if (document.documentElement.scrollWidth > window.innerWidth)
            list.push(`horizontal overflow: ${document.documentElement.scrollWidth} px`)
          for (const img of document.images) {
            if (img.complete && !img.naturalWidth)
              list.push(`broken image: ${img.getAttribute('src')}`)
          }

          // Contrast of visible text on a plain background colour (gradients and images are skipped).
          const canvas = document.createElement('canvas').getContext('2d', { willReadFrequently: true })
          const rgba = (color) => {
            canvas.clearRect(0, 0, 1, 1)
            canvas.fillStyle = color
            canvas.fillRect(0, 0, 1, 1)
            return [...canvas.getImageData(0, 0, 1, 1).data]
          }
          const luminance = ([r, g, b]) => [r, g, b].map(v => v / 255).map(v => v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4).reduce((sum, v, i) => sum + v * [0.2126, 0.7152, 0.0722][i], 0)
          const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT)
          for (let node = walker.nextNode(); node; node = walker.nextNode()) {
            const el = node.parentElement
            if (!node.textContent.trim() || !el.offsetParent || el.closest('.proto-bar, [aria-hidden="true"], .visually-hidden, script, style'))
              continue
            let layer = el
            let back = null
            while (layer && !back) {
              const style = getComputedStyle(layer)
              if (style.backgroundImage !== 'none' && !layer.matches('.btn, .icon-btn, .chip'))
                break
              const color = rgba(style.backgroundColor)
              if (color[3] === 255)
                back = color
              else if (color[3] > 0)
                break
              layer = layer.parentElement
            }
            const fore = rgba(getComputedStyle(el).color)
            if (!back || fore[3] < 255)
              continue
            const [hi, lo] = [luminance(fore), luminance(back)].sort((a, b) => b - a)
            const ratio = (hi + 0.05) / (lo + 0.05)
            if (ratio < 4.5)
              list.push(`contrast ${ratio.toFixed(2)}: "${node.textContent.trim().slice(0, 40)}"`)
          }

          if (narrow) {
            for (const el of document.querySelectorAll('body > :not(.proto-bar, aside) :is(a, button, input, select)')) {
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
console.log(problems.length ? problems.join('\n') : '[capture] no script error, no broken image, no overflow, no low contrast, no small target')
