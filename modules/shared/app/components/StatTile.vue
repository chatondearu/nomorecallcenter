<script setup lang="ts">
defineProps<{
  label: string
  value: string | number
  /** Period or scope of the figure: "30 derniers jours". */
  support?: string
}>()
</script>

<template>
  <article class="flex flex-col gap-xs rounded-card bg-system-surface-container p-md">
    <p class="text-label-lg text-system-on-surface-variant">
      {{ label }}
    </p>
    <p class="text-headline-md text-system-on-surface num">
      {{ value }}
    </p>
    <p v-if="support" class="text-body-sm text-system-on-surface-variant">
      {{ support }}
    </p>
  </article>
</template>
