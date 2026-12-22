import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vitest/config'

export default defineConfig({
  // Kit components are mounted by visual-kit.test.ts.
  plugins: [vue()],
  test: {
    include: ['unocss/**/*.test.ts', 'app/**/*.test.ts', 'specimen/**/*.test.ts'],
    server: {
      deps: {
        inline: ['@material/material-color-utilities'],
      },
    },
  },
})
