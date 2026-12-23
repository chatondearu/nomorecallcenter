#!/usr/bin/env node
/**
 * UI parity, layer 3 (ADR-013): every pair of design/parity.json, product next to prototype,
 * into design/shots/parity/ (git-ignored). No pixel comparison: it fails only on what a
 * capture proves (no capture, script error, horizontal overflow, control under 44 px below md).
 *
 * Pair: { surface: "admin", route, prototype, selector? | state?, anonymous?, emptyInstance? }
 *       { surface: "android", screen, prototype, selector? | state? }
 * `state` is a value of the page's state switch; `selector` picks one of side-by-side states.
 * Android product shots are read from design/shots/parity/android/<screen>-<theme>.png.
 */
import fs from 'node:fs/promises'
import path from 'node:path'
import process from 'node:process'
import { pathToFileURL } from 'node:url'
import { launchBrowser } from './playwright-browser.mjs'
import { root, startAdmin } from './ui-parity-admin.mjs'

const VIEWPORTS = {
  admin: [{ width: 1440, height: 900 }, { width: 375, height: 900 }],
  android: [{ width: 412, height: 915 }],
}

const readJson = async file => JSON.parse(await fs.readFile(path.join(root, file), 'utf8'))
const pairs = await readJson('design/parity.json')
const out = path.join(root, 'design', 'shots', 'parity')
await fs.mkdir(out, { recursive: true })

const storage = path.join(root, '.playwright', 'admin.json')
const storageState = await fs.access(storage).then(() => storage, () => undefined)

const external = process.env.DEV_URL_ADMIN?.replace(/\/$/, '')
const admin = !pairs.some(pair => pair.surface === 'admin')
  ? null
  : external ? { base: external, stop() {} } : await startAdmin()
const browser = await launchBrowser()
const problems = []

// `emptyInstance` pairs exist only before the first account, the others only after it: run once
// on each. When the instance cannot be read, every pair is tried.
const needsSetup = admin
  ? await fetch(`${admin.base}/api/setup`).then(res => res.json()).then(body => body.needsSetup, () => undefined)
  : undefined
const selected = typeof needsSetup === 'boolean'
  ? pairs.filter(pair => Boolean(pair.emptyInstance) === needsSetup)
  : pairs
const skipped = pairs.filter(pair => !selected.includes(pair)).map(pair => pair.route ?? pair.screen)
if (skipped.length)
  console.log(`[ui-parity] skipped, instance ${needsSetup ? 'without' : 'with'} account: ${skipped.join(' ')}`)

async function prototypeShot(page, pair) {
  const url = pathToFileURL(path.join(root, 'design', 'prototypes', pair.prototype)).href
  await page.goto(pair.state ? `${url}#${pair.state}` : url, { waitUntil: 'load' })
  if (pair.state && !await page.locator(`#states [data-go="${pair.state}"]`).count())
    throw new Error(`no state "${pair.state}" in ${pair.prototype}`)
  return pair.selector ? page.locator(pair.selector).screenshot() : page.screenshot({ fullPage: true })
}

/** What a capture can prove about the product page. */
function inspect(page, narrow) {
  return page.evaluate((narrow) => {
    const found = []
    if (document.documentElement.scrollWidth > window.innerWidth)
      found.push(`horizontal overflow: ${document.documentElement.scrollWidth} px`)
    if (narrow) {
      for (const el of document.querySelectorAll('a, button, select, input:not([type="hidden"]), [role="button"]')) {
        const { width, height } = el.getBoundingClientRect()
        // A link inside a sentence is exempt (WCAG 2.5.8).
        if (width > 1 && height > 0 && height < 44 && getComputedStyle(el).display !== 'inline')
          found.push(`target ${Math.round(height)} px: ${el.tagName.toLowerCase()} "${(el.getAttribute('aria-label') || el.textContent || el.getAttribute('name') || '').trim().slice(0, 40)}"`)
      }
    }
    return found
  }, narrow)
}

async function sheet(page, file, title, product, prototype) {
  const column = (label, png) => `<figure><figcaption>${label}</figcaption>${png
    ? `<img src="data:image/png;base64,${png.toString('base64')}">`
    : '<p>no product capture</p>'}</figure>`
  await page.setContent(`<style>body{margin:0;padding:16px;background:#888;font:14px sans-serif;width:max-content}
    div{display:flex;gap:16px;align-items:flex-start}figure{margin:0;background:#fff;padding:8px}
    img{display:block;max-width:none}p{width:320px}</style>
    <h1 style="font-size:16px">${title}</h1><div>${column('product', product)}${column('prototype', prototype)}</div>`)
  await page.screenshot({ path: file, fullPage: true })
}

try {
  for (const pair of selected) {
    const name = pair.surface === 'android' ? pair.screen : pair.route.replace(/^\//, '').replace(/\//g, '_') || 'home'
    for (const theme of ['light', 'dark']) {
      for (const viewport of VIEWPORTS[pair.surface]) {
        const label = `${pair.surface} ${name} ${theme} w${viewport.width}`
        // A signed-in admin is redirected away from /login: that pair is captured without a session.
        const context = await browser.newContext({ colorScheme: theme, viewport, storageState: pair.anonymous ? undefined : storageState })
        const page = await context.newPage()
        let side = 'prototype'
        page.on('pageerror', error => problems.push(`${label} ${side}: script error: ${error.message}`))
        try {
          const prototype = await prototypeShot(page, pair)
          let product = null
          if (pair.surface === 'android') {
            product = await fs.readFile(path.join(out, 'android', `${pair.screen}-${theme}.png`)).catch(() => null)
            // A registered screen without a shot must not pass as green.
            if (!product)
              problems.push(`${label}: no product capture (ScreenCaptureTest)`)
          }
          else {
            side = 'product'
            const response = await page.goto(`${admin.base}${pair.route}`, { waitUntil: 'networkidle' })
            if (!response?.ok())
              throw new Error(`HTTP ${response?.status()} on ${pair.route}`)
            // A redirect (no session) would put another screen next to the prototype.
            const landed = new URL(page.url()).pathname
            if (landed !== pair.route)
              throw new Error(`${pair.route} redirected to ${landed}; run pnpm design:auth`)
            product = await page.screenshot({ fullPage: true })
            problems.push(...(await inspect(page, viewport.width < 768)).map(text => `${label}: ${text}`))
          }
          const file = path.join(out, `${pair.surface}-${name}-${theme}-w${viewport.width}.png`)
          await sheet(page, file, `${label}${product ? '' : ' (no product capture)'}`, product, prototype)
        }
        catch (error) {
          problems.push(`${label}: capture impossible: ${error.message.split('\n')[0]}`)
        }
        await context.close()
      }
    }
  }
}
finally {
  await browser.close()
  admin?.stop()
}

// Screens the design loop knows and no pair covers yet (each slice registers its own).
const webRoutes = (await readJson('design/routes.json')).admin.paths
const androidRoutes = (await readJson('design/android-routes.json')).routes.map(r => r.route)
const paired = (surface, key) => new Set(pairs.filter(p => p.surface === surface).map(p => p[key]))
console.log(`[ui-parity] no pair yet: admin ${webRoutes.filter(r => !paired('admin', 'route').has(r)).join(' ') || '-'}; android ${androidRoutes.filter(r => !paired('android', 'screen').has(r)).join(' ') || '-'}`)

console.log(`[ui-parity] sheets: ${path.relative(root, out)}`)
console.log(problems.length ? problems.join('\n') : '[ui-parity] captures: no script error, no overflow, no small target')
process.exit(problems.length ? 1 : 0)
