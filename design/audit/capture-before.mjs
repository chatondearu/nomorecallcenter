#!/usr/bin/env node
/**
 * "Before" captures of the current web UI (design audit phase 2, step 0).
 *
 *   pnpm dev:design                      # API :3000 + admin :3001
 *   node design/audit/seed-before.mjs    # demo data, throwaway database
 *   node design/audit/capture-before.mjs
 *
 * Writes design/audit/before/web/: every route of design/routes.json at
 * 375 / 768 / 1440, the states a URL cannot reach (login error, invitation
 * created, number revealed, mobile menu), and measured.json with the contrast
 * of the rendered colours the audit could only compute (ADM-01, ADM-05).
 */
import fs from 'node:fs/promises'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import { launchBrowser } from '../../scripts/playwright-browser.mjs'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..', '..')
const out = path.join(root, 'design', 'audit', 'before', 'web')
const routes = JSON.parse(await fs.readFile(path.join(root, 'design', 'routes.json'), 'utf8'))
const base = group => (process.env[group.baseEnv] || group.baseDefault).replace(/\/$/, '')
const site = base(routes.site)
const admin = base(routes.admin)
const email = process.env.DESIGN_ADMIN_EMAIL || 'admin@example.com'
const password = process.env.DESIGN_ADMIN_PASSWORD || 'AdminPass123!'
const WIDTHS = [375, 768, 1440]

const slug = route => (route === '/' ? 'home' : route.replace(/^\//, '').replace(/\//g, '_'))

await fs.mkdir(out, { recursive: true })
const browser = await launchBrowser()
const context = await browser.newContext()
const page = await context.newPage()

async function shot(name, width) {
  const file = path.join(out, `${name}-w${width}.png`)
  await page.screenshot({ path: file, fullPage: true })
  console.log(`[before] ${path.relative(root, file)}`)
}

async function open(url, width) {
  await page.setViewportSize({ width, height: 900 })
  await page.goto(url, { waitUntil: 'networkidle' })
}

async function captureRoutes(name, origin, paths) {
  for (const route of paths) {
    for (const width of WIDTHS) {
      await open(`${origin}${route}`, width)
      await shot(`${name}-${slug(route)}`, width)
    }
  }
}

/** Rendered colours of one element, as the browser resolved them. */
function colours(selector) {
  return page.locator(selector).first().evaluate((el) => {
    const style = getComputedStyle(el)
    return { text: style.color, background: style.backgroundColor, border: style.borderTopColor }
  })
}

function luminance(rgb) {
  const [r, g, b] = rgb.match(/[\d.]+/g).slice(0, 3)
    .map(v => Number(v) / 255)
    .map(c => (c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4))
  return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

function ratio(a, b) {
  const [hi, lo] = [luminance(a), luminance(b)].sort((x, y) => y - x)
  return Number(((hi + 0.05) / (lo + 0.05)).toFixed(2))
}

// ---- Signed out: site, login, login error, measured colours ----------------

await captureRoutes('site', site, routes.site.paths)
const copyButton = await colours('button:has-text("Copier")')

await captureRoutes('admin', admin, ['/login'])
const submit = await colours('button[type="submit"]')
const field = await colours('input[name="email"]')
const form = await colours('form')

for (const width of [375, 1440]) {
  await open(`${admin}/login`, width)
  await page.getByLabel('E-mail').fill(email)
  await page.getByLabel('Mot de passe').fill('wrong-password')
  await page.getByRole('button', { name: 'Se connecter' }).click()
  await page.getByRole('alert').waitFor()
  await shot('admin-login-error', width)
}

const measured = {
  note: 'Colours read with getComputedStyle on the running dev UI; ratios are WCAG 2.x.',
  'ADM-01 FilledButton label on its container (/login "Se connecter")': { ...submit, ratio: ratio(submit.text, submit.background) },
  'ADM-01 FilledButton label on its container (site "Copier")': { ...copyButton, ratio: ratio(copyButton.text, copyButton.background) },
  'ADM-05 OutlinedField border on the form surface': { border: field.border, surface: form.background, ratio: ratio(field.border, form.background) },
  'ADM-05 OutlinedField border on the field fill': { border: field.border, fill: field.background, ratio: ratio(field.border, field.background) },
  'ADM-05 OutlinedField fill on the form surface': { fill: field.background, surface: form.background, ratio: ratio(field.background, form.background) },
}
await fs.writeFile(path.join(out, 'measured.json'), `${JSON.stringify(measured, null, 2)}\n`)
console.log(`[before] ${path.relative(root, path.join(out, 'measured.json'))}`)

// ---- Signed in: admin routes and states ------------------------------------

await open(`${admin}/login`, 1440)
await page.getByLabel('E-mail').fill(email)
await page.getByLabel('Mot de passe').fill(password)
await page.getByRole('button', { name: 'Se connecter' }).click()
await page.waitForURL(url => !url.pathname.endsWith('/login'), { timeout: 15_000 })

await captureRoutes('admin', admin, routes.admin.paths.filter(route => route !== '/login'))

await open(`${admin}/`, 375)
await page.getByRole('button', { name: 'Menu' }).click()
await shot('admin-home-menu-open', 375)

for (const width of [375, 1440]) {
  await open(`${admin}/invites`, width)
  await page.getByLabel('E-mail (optionnel)').fill('invite@example.com')
  await page.getByRole('button', { name: 'Créer une invitation' }).click()
  await page.getByText('Invitation créée').waitFor()
  await shot('admin-invites-created', width)
}

for (const width of [375, 1440]) {
  await open(`${admin}/events`, width)
  page.once('dialog', dialog => dialog.accept())
  await page.getByRole('button', { name: 'Révéler' }).first().click()
  await page.locator('li [role="status"]').first().waitFor()
  await shot('admin-events-revealed', width)
}

await browser.close()
console.log(`[before] done → ${path.relative(root, out)}`)
