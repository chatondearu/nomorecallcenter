<script setup lang="ts">
defineProps<{
  selected?: boolean
  /** One choice of a `role="radiogroup"` wrapper, which owns the arrow keys and `tabindex`. */
  radio?: boolean
}>()
</script>

<template>
  <button
    type="button"
    :role="radio ? 'radio' : undefined"
    :aria-checked="radio ? selected : undefined"
    :aria-pressed="radio ? undefined : selected"
    class="min-h-8 inline-flex cursor-pointer items-center gap-xs border rounded-full px-3 text-label-lg state-layer max-md:min-h-target"
    :class="selected
      ? 'border-transparent bg-system-secondary-container text-system-on-secondary-container'
      : 'border-system-outline text-system-on-surface-variant'"
  >
    <slot />
  </button>
</template>
