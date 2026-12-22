<!--
  Derived from design/prototypes/brand/ (mark.svg, mark-small.svg, mark-mono.svg).
  Edit the SVG first, then this file.
-->
<script setup lang="ts">
import { svgA11y } from '../utils/brand'

// `size` in px. At 24 and below the tile switches to the small drawing (larger glyph,
// heavier stroke). `mono` draws the mark without its tile, in the current colour.
withDefaults(defineProps<{
  size?: number
  mono?: boolean
  label?: string
}>(), {
  size: 32,
})
</script>

<template>
  <svg
    v-if="mono"
    class="shrink-0"
    viewBox="0 0 48 48"
    :width="size"
    :height="size"
    v-bind="svgA11y(label)"
  >
    <path d="M10.63 37V15.12M10.63 27.63a10.63 10.63 0 0 1 21.25 0V37" fill="none" stroke="currentColor" stroke-width="8.13" stroke-linecap="round" stroke-linejoin="round" />
    <circle cx="37.13" cy="11.13" r="4.5" fill="currentColor" />
  </svg>
  <svg
    v-else-if="size <= 24"
    class="shrink-0"
    viewBox="0 0 24 24"
    :width="size"
    :height="size"
    v-bind="svgA11y(label)"
  >
    <rect width="24" height="24" rx="6" fill="var(--brand-pine)" />
    <path d="M5.69 18.14V7.81M5.69 13.71a5.01 5.01 0 0 1 10.03 0V18.14" fill="none" stroke="var(--brand-paper)" stroke-width="4.13" stroke-linecap="round" stroke-linejoin="round" />
    <circle cx="18.2" cy="5.92" r="2.3" fill="var(--brand-tilleul)" />
  </svg>
  <svg
    v-else
    class="shrink-0"
    viewBox="0 0 48 48"
    :width="size"
    :height="size"
    v-bind="svgA11y(label)"
  >
    <rect width="48" height="48" rx="13" fill="var(--brand-pine)" />
    <path d="M13.3 34.4V16.9M13.3 26.9a8.5 8.5 0 0 1 17 0V34.4" fill="none" stroke="var(--brand-paper)" stroke-width="6.5" stroke-linecap="round" stroke-linejoin="round" />
    <circle cx="34.5" cy="13.7" r="3.6" fill="var(--brand-tilleul)" />
  </svg>
</template>
