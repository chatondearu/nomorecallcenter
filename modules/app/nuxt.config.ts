export default defineNuxtConfig({
  extends: ['@nmcc/shared'],

  devServer: {
    host: '127.0.0.1',
    port: 3000,
  },

  app: {
    head: {
      link: [{ rel: 'icon', type: 'image/svg+xml', href: '/favicon.svg' }],
    },
  },

  nitro: {
    esbuild: {
      options: {
        target: 'esnext',
      },
    },
  },

  runtimeConfig: {
    databaseUrl: process.env.DATABASE_URL || '',
    betterAuthSecret: process.env.BETTER_AUTH_SECRET || '',
    betterAuthUrl: process.env.BETTER_AUTH_URL || '',
    bootstrapAdminEmail: process.env.BOOTSTRAP_ADMIN_EMAIL || '',
    eventsRetentionDays: process.env.EVENTS_RETENTION_DAYS || '90',
  },
})

