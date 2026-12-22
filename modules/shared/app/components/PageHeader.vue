<script setup lang="ts">
defineProps<{
  title: string
  description?: string
}>()
</script>

<template>
  <header class="flex flex-wrap items-end justify-between gap-md">
    <div>
      <h1 class="text-headline-sm text-system-on-surface">
        {{ title }}
      </h1>
      <p v-if="description" class="mt-xs text-system-on-surface-variant">
        {{ description }}
      </p>
    </div>
    <slot name="action" />
  </header>
</template>
