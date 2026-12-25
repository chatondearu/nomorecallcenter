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

  // The invitation token is a secret in the address of the join page.
  routeRules: {
    '/rejoindre': {
      headers: {
        'referrer-policy': 'no-referrer',
        'x-robots-tag': 'noindex',
        'cache-control': 'no-store',
      },
    },
    // Rendered with the signed-in account.
    '/compte': {
      headers: {
        'x-robots-tag': 'noindex',
        'cache-control': 'no-store',
      },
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

