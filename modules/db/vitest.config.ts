import { defineConfig } from 'vitest/config'

export default defineConfig({
  test: {
    include: ['src/**/*.test.ts'],
    env: { NUMBER_HASH_SECRET: 'test-secret' },
  },
})
