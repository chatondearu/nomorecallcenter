<script setup lang="ts">
defineProps<{
  to: string
  /** Count shown at the end: pending proposals. */
  badge?: string | number
}>()
</script>

<template>
  <!-- NuxtLink sets `aria-current="page"` on the active route; the selected style follows it. -->
  <NuxtLink
    :to="to"
    class="min-h-control flex items-center gap-3 rounded-control px-3 text-label-lg text-system-on-surface-variant no-underline state-layer aria-[current=page]:bg-system-secondary-container aria-[current=page]:text-system-on-secondary-container max-md:min-h-target"
  >
    <slot name="icon" />
    <slot />
    <span v-if="badge !== undefined" class="ml-auto text-label-md num">{{ badge }}</span>
  </NuxtLink>
</template>
