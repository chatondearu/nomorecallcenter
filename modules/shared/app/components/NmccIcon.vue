<script setup lang="ts">
import type { NmccIconName } from '../utils/brand'
import { svgA11y } from '../utils/brand'

// Decorative by default: pass `label` only when the icon stands alone.
const props = withDefaults(defineProps<{
  name: NmccIconName
  label?: string
  size?: number
}>(), {
  size: 24,
})

onMounted(() => {
  if (import.meta.dev && !document.getElementById(`i-${props.name}`))
    console.warn('[NmccIcon] no sprite on the page: mount <NmccIconSprite /> once in the app root')
})
</script>

<template>
  <svg
    class="shrink-0"
    :width="size"
    :height="size"
    v-bind="svgA11y(label)"
  >
    <use :href="`#i-${name}`" />
  </svg>
</template>
