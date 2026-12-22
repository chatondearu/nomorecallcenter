<!--
  Derived from design/prototypes/brand/icons.svg (symbols "brand-light-on", "brand-light-off").
  Edit the SVG first, then this file.
-->
<script setup lang="ts">
// The mark as a watermark in the current colour, its dot lit (tilleul, ringed with
// on-primary) or hollow. Decorative: the word next to it carries the state.
// It settles once when it appears or when `lit` changes (320 ms, the calm curve of the
// brand); immediate with "reduce motion". The key makes a new element on each change, and
// @starting-style runs on the server-rendered element too, so hydration does not replay it.
withDefaults(defineProps<{
  lit: boolean
  size?: number
}>(), {
  size: 112,
})
</script>

<template>
  <svg
    :key="String(lit)"
    class="pointer-events-none shrink-0 transition duration-320 ease-[cubic-bezier(0.2,0,0,1)] starting:opacity-0 starting:-translate-y-2 motion-reduce:transition-none"
    viewBox="0 0 48 48"
    :width="size"
    :height="size"
    aria-hidden="true"
  >
    <path d="M10.63 37V15.12M10.63 27.63a10.63 10.63 0 0 1 21.25 0V37" fill="none" stroke="currentColor" stroke-width="8.13" stroke-linecap="round" stroke-linejoin="round" :opacity="lit ? 0.16 : 0.12" />
    <circle v-if="lit" cx="37.13" cy="11.13" r="4.5" stroke-width="1.3" fill="var(--brand-tilleul)" stroke="var(--um3-on-primary)" />
    <circle v-else cx="37.13" cy="11.13" r="3.6" fill="none" stroke="currentColor" stroke-width="1.8" opacity=".6" />
  </svg>
</template>
