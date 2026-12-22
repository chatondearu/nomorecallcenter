<script setup lang="ts">
// Inline notice: new events, stale data, a failed load.
withDefaults(defineProps<{
  tone?: 'neutral' | 'watch' | 'error'
}>(), {
  tone: 'neutral',
})

const tones = {
  neutral: 'bg-system-secondary-container text-system-on-secondary-container',
  watch: 'bg-system-status-watch-container text-system-on-status-watch-container',
  error: 'bg-system-error-container text-system-on-error-container',
} as const
</script>

<template>
  <!-- An action in the banner takes the banner's content colour, not primary. -->
  <div
    :role="tone === 'error' ? 'alert' : 'status'"
    class="flex flex-wrap items-center gap-x-md gap-y-sm rounded-control px-md py-sm [&_a]:text-inherit [&_button]:text-inherit"
    :class="tones[tone]"
  >
    <p class="min-w-48 flex-1">
      <slot />
    </p>
    <slot name="action" />
  </div>
</template>
