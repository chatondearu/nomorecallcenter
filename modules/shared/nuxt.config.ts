import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import tokens from '../../design/tokens/md3-colors.json'
import { addSpecimenPage } from './specimen/register'

const currentDir = dirname(fileURLToPath(import.meta.url))

export default defineNuxtConfig({
  modules: [
    '@unocss/nuxt',
  ],

  // Consumers (admin, app) have no local uno.config; load the layer preset.
  unocss: {
    configFile: join(currentDir, 'uno.config.ts'),
  },

  css: [
    // presetUno preflight only sets CSS variables; the style reset lives here.
    '@unocss/reset/tailwind.css',
    // Fonts are bundled and served by the instance: no request leaves for a font CDN.
    '@fontsource-variable/roboto-flex/wght.css',
    '@fontsource-variable/roboto-mono/wght.css',
    join(currentDir, 'app/assets/css/main.css'),
  ],

  hooks: {
    'pages:extend': pages => addSpecimenPage(pages, process.env),
  },

  experimental: {
    payloadExtraction: false,
    renderJsonPayloads: true,
  },

  app: {
    head: {
      htmlAttrs: { lang: 'fr' },
      meta: [
        { name: 'viewport', content: 'width=device-width, initial-scale=1' },
        // The `surface` role of each scheme, as the page background.
        { name: 'theme-color', content: tokens.light.surface, media: '(prefers-color-scheme: light)' },
        { name: 'theme-color', content: tokens.dark.surface, media: '(prefers-color-scheme: dark)' },
      ],
    },
  },

  typescript: {
    strict: true,
  },
})
