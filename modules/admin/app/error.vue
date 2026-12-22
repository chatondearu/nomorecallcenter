<script setup lang="ts">
const props = defineProps<{
  error: { statusCode?: number }
}>()

const title = computed(() => props.error.statusCode === 404 ? 'Page introuvable' : 'Une erreur est survenue')

useHead({ title })
</script>

<template>
  <main class="min-h-screen flex flex-col items-center justify-center gap-md bg-system-background p-md text-center text-system-on-background">
    <h1 class="text-headline-sm">
      {{ title }}
    </h1>
    <p class="text-system-on-surface-variant">
      {{ error.statusCode === 404 ? 'Cette adresse ne correspond à aucune page de l’administration.' : 'La page n’a pas pu s’afficher. Réessayez depuis la vue d’ensemble.' }}
    </p>
    <Button @click="clearError({ redirect: '/' })">
      Retour à la vue d’ensemble
    </Button>
  </main>
</template>
