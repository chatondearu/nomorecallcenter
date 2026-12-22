<script setup lang="ts">
import StatusPill from './StatusPill.vue'

withDefaults(defineProps<{
  /** Prefix or hash. The caller chooses; this row does not apply storage policy (ADR-010). */
  title: string
  reason?: string
  time: string
  /** The word of the pill: "Bloqué", "Autorisé", "Analysé". */
  status: string
  tone?: 'neutral' | 'blocked' | 'allowed' | 'watch' | 'info'
  /** ISO timestamp for the machine-readable time. Display stays in `time`. */
  dateTime?: string
}>(), {
  reason: '',
  tone: 'neutral',
})

// Leading icon circle, same containers as the pill.
const leading = {
  neutral: 'bg-system-surface-container-highest text-system-on-surface-variant',
  blocked: 'bg-system-status-blocked-container text-system-on-status-blocked-container',
  allowed: 'bg-system-status-allowed-container text-system-on-status-allowed-container',
  watch: 'bg-system-status-watch-container text-system-on-status-watch-container',
  info: 'bg-system-tertiary-container text-system-on-tertiary-container',
} as const
</script>

<template>
  <div class="flex items-center gap-3 border border-system-outline-variant rounded-card bg-system-surface px-md py-3">
    <span
      v-if="$slots.icon"
      class="h-10 w-10 flex shrink-0 items-center justify-center rounded-full"
      :class="leading[tone]"
      aria-hidden="true"
    >
      <slot name="icon" />
    </span>
    <div class="min-w-0 flex-1">
      <p class="truncate text-title-sm text-system-on-surface num">
        {{ title }}
      </p>
      <p v-if="reason" class="truncate text-body-sm text-system-on-surface-variant">
        {{ reason }}
      </p>
    </div>
    <StatusPill :tone="tone">
      {{ status }}
    </StatusPill>
    <time :datetime="dateTime" class="shrink-0 text-body-sm text-system-on-surface-variant num">{{ time }}</time>
  </div>
</template>
