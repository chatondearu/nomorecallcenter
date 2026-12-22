#!/usr/bin/env node
/**
 * Captures for the site prototype pages.
 *
 *   pnpm install
 *   node design/prototypes/site/capture.mjs            # review captures of the site pages
 *   node design/prototypes/site/capture.mjs --screens  # also refresh the app screens the landing embeds
 *   node design/prototypes/site/capture.mjs --slices   # also one capture per viewport height (slices/)
 *
 * Review captures: every page (and every state of the join page) at 375, 768 and 1440,
 * light and dark, into design/shots/prototypes/site/ (git-ignored). Also prints what a
 * capture cannot show: script errors, horizontal overflow, controls under 44 px at 375,
 * and text under the WCAG AA contrast ratio.
 *
 * --screens: the landing shows real app screens. They are element captures of the
 * Android prototype pages (design/prototypes/android/), written to site/assets/screens/
 * and committed. Run it again when one of those prototype screens changes.
 */
import fs from 'node:fs/promises'
import path from 'node:path'
import process from 'node:process'
import { fileURLToPath, pathToFileURL } from 'node:url'
import { launchBrowser } from '../../../scripts/playwright-browser.mjs'

const here = path.dirname(fileURLToPath(import.meta.url))
const out = path.resolve(here, '..', '..', 'shots', 'prototypes', 'site')
const screensOut = path.join(here, 'assets', 'screens')
const androidDir = path.resolve(here, '..', 'android')
const WIDTHS = [375, 768, 1440]
const THEMES = ['light', 'dark']
const SLICES = process.argv.includes('--slices')

/** name -> [android prototype file, index of the state on that page] */
const SCREENS = {
  'home': ['02-home.html', 0],
  'rules': ['04-rules.html', 0],
  'journal': ['03-journal.html', 0],
  'journal-actions': ['03-journal.html', 1],
  'stats': ['06-stats.html', 0],
}

const browser = await launchBrowser()

if (process.argv.includes('--screens')) {
  await fs.mkdir(screensOut, { recursive: true })
  for (const theme of THEMES) {
    const context = await browser.newContext({ colorScheme: theme, deviceScaleFactor: 2, viewport: { width: 1280, height: 1000 } })
    const page = await context.newPage()
    for (const [name, [file, index]] of Object.entries(SCREENS)) {
      await page.goto(pathToFileURL(path.join(androidDir, file)).href, { waitUntil: 'load' })
      // The site draws its own phone around the screen: capture a square-cornered screen.
      await page.addStyleTag({ content: '.device { border: 0 !important; border-radius: 0 !important; }' })
      await page.locator('.states .device').nth(index).screenshot({ path: path.join(screensOut, `${name}-${theme}.png`) })
    }
    await context.close()
  }
  console.log(`[capture] screens: ${path.relative(process.cwd(), screensOut)}`)
}

const pages = (await fs.readdir(here)).filter(file => file.endsWith('.html')).sort()
const problems = []
await fs.mkdir(out, { recursive: true })

for (const theme of THEMES) {
  for (const width of WIDTHS) {
    // Reduced motion: scroll-driven reveals would leave off-screen sections transparent in a full-page capture.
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
          await page.goto('about:blank')
          await page.goto(`${url}#${state}`, { waitUntil: 'load' })
        }
        // Lazy images below the fold must be in the capture.
        await page.evaluate(async () => {
          for (const img of document.images)
            img.loading = 'eager'
          await Promise.all([...document.images].filter(img => img.offsetParent && !img.complete).map(img => new Promise((resolve) => {
            img.onload = img.onerror = resolve
          })))
        })
        const name = [file.replace('.html', ''), state, theme, `w${width}`].filter(Boolean).join('-')
        await page.screenshot({ path: path.join(out, `${name}.png`), fullPage: true })
        if (SLICES) {
          // One capture per viewport height: readable at full scale, unlike a 6000 px page.
          const height = await page.evaluate(() => document.documentElement.scrollHeight)
          for (let y = 0, i = 1; y < height; y += 900, i++) {
            await page.evaluate(top => window.scrollTo(0, top), y)
            await page.screenshot({ path: path.join(out, 'slices', `${name}-${String(i).padStart(2, '0')}.png`) })
          }
          await page.evaluate(() => window.scrollTo(0, 0))
        }
        problems.push(...(await page.evaluate(audit, width < 768)).map(text => `${current}: ${text}`))
      }
    }
    await context.close()
  }
}

await browser.close()
console.log(`[capture] ${path.relative(process.cwd(), out)}`)
console.log(problems.length ? problems.join('\n') : '[capture] no script error, no overflow, no small target, no low contrast')

/** Runs in the page. The prototype strip is scaffolding: only the page itself is measured. */
function audit(narrow) {
  const list = []
  const inPage = el => !el.closest('[aria-label="Barre du prototype"]')

  if (document.documentElement.scrollWidth > window.innerWidth)
    list.push(`horizontal overflow: ${document.documentElement.scrollWidth} px`)
  for (const img of document.images) {
    if (img.offsetParent && !img.naturalWidth)
      list.push(`image not loaded: ${img.getAttribute('src')}`)
  }

  if (narrow) {
    for (const el of document.querySelectorAll('a, button, input, select')) {
      const box = el.getBoundingClientRect()
      // Links inside running text are exempt (WCAG 2.5.8, inline exception).
      if (inPage(el) && box.height > 0 && box.height < 44 && !el.classList.contains('link'))
        list.push(`target ${Math.round(box.height)} px: ${el.tagName.toLowerCase()} "${(el.getAttribute('aria-label') || el.textContent || el.name).trim().slice(0, 40)}"`)
    }
  }

  // Contrast of every visible text node against the first opaque background behind it.
  const canvas = document.createElement('canvas').getContext('2d', { willReadFrequently: true })
  const rgba = (color) => {
    canvas.clearRect(0, 0, 1, 1)
    canvas.fillStyle = color
    canvas.fillRect(0, 0, 1, 1)
    const [r, g, b, a] = canvas.getImageData(0, 0, 1, 1).data
    return [r, g, b, a / 255]
  }
  const over = (top, bottom) => top.slice(0, 3).map((c, i) => c * top[3] + bottom[i] * (1 - top[3]))
  const luminance = rgb => rgb
    .map(v => v / 255)
    .map(c => (c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4))
    .reduce((sum, c, i) => sum + c * [0.2126, 0.7152, 0.0722][i], 0)
  const backgroundOf = (el) => {
    const layers = []
    for (let node = el; node; node = node.parentElement) {
      const style = getComputedStyle(node)
      // A gradient or image behind the text cannot be measured here.
      if (style.backgroundImage !== 'none' && !style.backgroundImage.includes('rgba(0, 0, 0, 0)'))
        return null
      const color = rgba(style.backgroundColor)
      if (color[3] > 0)
        layers.push(color)
      if (color[3] === 1)
        break
    }
    return layers.reduceRight((bottom, layer) => over(layer, bottom), [255, 255, 255])
  }
  const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT)
  const seen = new Set()
  while (walker.nextNode()) {
    const el = walker.currentNode.parentElement
    if (!walker.currentNode.textContent.trim() || seen.has(el) || !inPage(el) || !el.checkVisibility({ opacityProperty: true, visibilityProperty: true }) || el.closest('[aria-hidden="true"], svg, script, style'))
      continue
    seen.add(el)
    const background = backgroundOf(el)
    if (!background)
      continue
    const style = getComputedStyle(el)
    const text = over(rgba(style.color), background)
    const [hi, lo] = [luminance(text), luminance(background)].sort((a, b) => b - a)
    const ratio = (hi + 0.05) / (lo + 0.05)
    const size = Number.parseFloat(style.fontSize)
    const large = size >= 24 || (size >= 18.66 && Number(style.fontWeight) >= 700)
    if (ratio < (large ? 3 : 4.5))
      list.push(`contrast ${ratio.toFixed(2)}: "${el.textContent.trim().slice(0, 40)}"`)
  }
  return [...new Set(list)]
}
