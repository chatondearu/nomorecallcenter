<script setup lang="ts">
// The default slot is the word ("Bloqué", "Autorisé"): colour never carries the status alone.
withDefaults(defineProps<{
  tone?: 'neutral' | 'blocked' | 'allowed' | 'watch' | 'info'
}>(), {
  tone: 'neutral',
})

const tones = {
  neutral: 'bg-system-surface-container-highest text-system-on-surface-variant',
  blocked: 'bg-system-status-blocked-container text-system-on-status-blocked-container',
  allowed: 'bg-system-status-allowed-container text-system-on-status-allowed-container',
  watch: 'bg-system-status-watch-container text-system-on-status-watch-container',
  info: 'bg-system-tertiary-container text-system-on-tertiary-container',
} as const
</script>

<template>
  <span
    class="min-h-6 inline-flex items-center gap-xs whitespace-nowrap rounded-full px-sm text-label-md"
    :class="tones[tone]"
  >
    <slot name="icon" />
    <slot />
  </span>
</template>
