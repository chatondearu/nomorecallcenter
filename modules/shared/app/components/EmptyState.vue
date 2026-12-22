<script setup lang="ts">
// An illustration or icon, one sentence, one action.
defineProps<{
  title: string
}>()
</script>

<template>
  <div class="flex flex-col items-center gap-sm px-md py-xl text-center text-system-on-surface-variant">
    <slot name="illustration" />
    <p class="text-title-md text-system-on-surface">
      {{ title }}
    </p>
    <p v-if="$slots.default">
      <slot />
    </p>
    <div v-if="$slots.action" class="mt-sm">
      <slot name="action" />
    </div>
  </div>
</template>
