<script setup lang="ts">
const { user, signOut } = useAdminSession()
const route = useRoute()
const navOpen = ref(false)

watch(() => route.path, () => {
  navOpen.value = false
})

const links = [
  { to: '/', label: 'Vue d’ensemble', icon: 'dashboard' },
  { to: '/proposals', label: 'Modération', icon: 'inbox' },
  { to: '/shared-list', label: 'Liste partagée', icon: 'list' },
  { to: '/lists', label: 'Listes', icon: 'shield' },
  { to: '/invites', label: 'Membres et invitations', icon: 'group' },
  { to: '/events', label: 'Événements', icon: 'call' },
  { to: '/deletions', label: 'Suppression de comptes', icon: 'close' },
] as const

async function onSignOut() {
  await signOut()
  await navigateTo('/login')
}
</script>

<template>
  <div class="min-h-screen flex flex-col md:flex-row bg-system-background text-system-on-background">
    <a
      href="#contenu"
      class="sr-only focus:not-sr-only focus:absolute focus:z-50 focus:bg-system-surface focus:p-sm focus:text-system-primary"
    >
      Aller au contenu
    </a>
    <div class="md:hidden flex items-center justify-between gap-md px-md py-sm bg-system-surface-container-low">
      <BrandLogo :height="24" />
      <Button
        variant="text"
        :aria-expanded="navOpen"
        aria-controls="admin-nav"
        @click="navOpen = !navOpen"
      >
        Menu
      </Button>
    </div>
    <aside
      id="admin-nav"
      class="w-full md:w-72 shrink-0 border-r border-system-outline-variant bg-system-surface-container-low p-md flex-col gap-md"
      :class="navOpen ? 'flex' : 'hidden md:flex'"
    >
      <div class="flex flex-col gap-xs px-3">
        <BrandLogo class="max-md:hidden" :height="22" />
        <p class="text-body-sm text-system-on-surface-variant">
          Administration
        </p>
      </div>

      <nav class="flex flex-col gap-xs flex-1" aria-label="Administration">
        <NavItem v-for="link in links" :key="link.to" :to="link.to">
          <template #icon>
            <NmccIcon :name="link.icon" />
          </template>
          {{ link.label }}
        </NavItem>
      </nav>

      <div class="flex flex-col items-start gap-xs border-t border-system-outline-variant pt-md">
        <p class="max-w-full truncate px-3 text-system-on-surface-variant" :title="user?.email">
          {{ user?.email }}
        </p>
        <Button variant="text" @click="onSignOut">
          Se déconnecter
        </Button>
      </div>
    </aside>

    <main id="contenu" tabindex="-1" class="min-w-0 flex-1 p-lg overflow-auto bg-system-surface">
      <slot />
    </main>
    <Toast />
  </div>
</template>
