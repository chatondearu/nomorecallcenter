<script setup lang="ts">
import { docsUrl, repoUrl } from '../utils/links'

useHead({
  title: 'nomorecallcenter',
  meta: [
    {
      name: 'description',
      content: 'Bloqueur d’appels de démarchage libre pour Android, avec une instance que vous pouvez héberger.',
    },
  ],
})

const nav = [
  { label: 'Fonctionnement', href: '#fonctionnement', wide: true },
  { label: 'Vie privée', href: '#vie-privee', wide: true },
  { label: 'Héberger', href: '#heberger', wide: true },
  { label: 'Documentation', href: docsUrl, wide: true },
  { label: 'Code source', href: repoUrl, wide: false },
]
</script>

<template>
  <!-- `site`: the public expression, body 16 / 24 (the default is the admin's 14 / 20). -->
  <div class="site min-h-dvh bg-system-background text-system-on-background">
    <a
      href="#contenu"
      class="sr-only focus:not-sr-only focus:absolute focus:z-50 focus:bg-system-surface focus:p-sm focus:text-system-primary"
    >
      Aller au contenu
    </a>
    <header class="site-wrap min-h-[72px] flex flex-wrap items-center justify-between gap-x-md">
      <p class="flex" translate="no">
        <BrandLogo :height="24" />
      </p>
      <nav class="flex items-center gap-xs -mr-3" aria-label="Projet">
        <Button
          v-for="link in nav"
          :key="link.label"
          variant="text"
          :href="link.href"
          class="!text-system-on-surface"
          :class="link.wide && 'max-lg:!hidden'"
        >
          {{ link.label }}
        </Button>
      </nav>
    </header>

    <main id="contenu" class="flex flex-col gap-[clamp(4.5rem,8vw,8rem)] overflow-x-clip pb-[clamp(4.5rem,8vw,8rem)]">
      <SiteHero />
      <SiteSteps />
      <SiteScreens />
      <SitePrivacy />
      <SiteLists />
      <SiteSelfHost />
      <SiteGetApp />
    </main>

    <SiteFooter />
  </div>
</template>
