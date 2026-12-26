<script setup lang="ts">
import { docsUrl, repoUrl } from '../../utils/links'

const links = [
  { label: 'Code source', href: repoUrl },
  { label: 'Documentation', href: docsUrl },
  { label: 'Licence AGPL-3.0', href: `${repoUrl}/blob/main/LICENSE` },
  { label: 'Données ARCEP', href: `${repoUrl}/blob/main/NOTICE` },
  { label: 'Confidentialité', href: '/privacy' },
  { label: 'Conditions d’utilisation', href: '/terms' },
]
</script>

<template>
  <footer class="border-t border-system-outline-variant pb-16 pt-xl text-body-md text-system-on-surface-variant">
    <div class="site-wrap grid gap-lg lg:grid-cols-[minmax(0,1fr)_auto] lg:items-start">
      <div class="flex flex-col gap-sm">
        <p class="flex text-system-on-surface" translate="no">
          <BrandLogo :height="24" />
        </p>
        <p>Logiciel libre sous licence AGPL-3.0. © 2026 les contributeurs de <span translate="no">nomorecallcenter</span>.</p>
      </div>
      <nav class="flex flex-wrap gap-xs -mx-3" aria-label="Pied de page">
        <Button v-for="link in links" :key="link.label" variant="text" size="sm" :href="link.href">
          {{ link.label }}
        </Button>
      </nav>
      <p class="max-w-[62ch] lg:col-span-2">
        La liste ARCEP reprend des préfixes du
        <a class="site-link" href="https://www.arcep.fr/la-regulation/grands-dossiers-thematiques-transverses/la-numerotation.html">plan de numérotation</a>
        publié par l’ARCEP. Elle est diffusée sous licence CC&nbsp;BY-SA.
      </p>
    </div>
  </footer>
</template>
