<!--
  Derived from design/prototypes/brand/ (logo.svg, logo-dark.svg, logo-mono.svg).
  Edit the SVG first, then this file.
-->
<script setup lang="ts">
import tokens from '../../../../design/tokens/md3-colors.json'

// `auto` follows the theme (the lockup of the prototypes). `light` and `dark` fix the name
// for a background that does not follow it. `mono` draws mark and name in the current colour.
// `height` in px is the height of the mark: 20 at least, the mark alone below.
const props = withDefaults(defineProps<{
  variant?: 'auto' | 'light' | 'dark' | 'mono'
  height?: number
}>(), {
  variant: 'auto',
  height: 28,
})

const ink = computed(() => ({
  auto: 'var(--um3-on-surface)',
  light: tokens.light.onSurface,
  dark: tokens.dark.onSurface,
  mono: undefined,
})[props.variant])
</script>

<template>
  <svg
    class="shrink-0"
    viewBox="0 0 386.31 48"
    :width="height * 386.31 / 48"
    :height="height"
    :style="{ color: ink }"
    role="img"
    aria-label="nomorecallcenter"
  >
    <template v-if="variant === 'mono'">
      <path d="M10.63 37V15.12M10.63 27.63a10.63 10.63 0 0 1 21.25 0V37" fill="none" stroke="currentColor" stroke-width="8.13" stroke-linecap="round" stroke-linejoin="round" />
      <circle cx="37.13" cy="11.13" r="4.5" fill="currentColor" />
    </template>
    <template v-else>
      <rect width="48" height="48" rx="13" fill="var(--brand-pine)" />
      <path d="M13.3 34.4V16.9M13.3 26.9a8.5 8.5 0 0 1 17 0V34.4" fill="none" stroke="var(--brand-paper)" stroke-width="6.5" stroke-linecap="round" stroke-linejoin="round" />
      <circle cx="34.5" cy="13.7" r="3.6" fill="var(--brand-tilleul)" />
    </template>
    <!-- The name, from wordmark.svg: "nomore" heavy, "callcenter" light. -->
    <g transform="translate(61 0.5)" fill="none" stroke="currentColor" stroke-linecap="round" stroke-linejoin="round">
      <path stroke-width="4.3" d="M2.15 32.5V15.5M2.15 22.75a7.25 7.25 0 0 1 14.5 0V32.5M25.15 24a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0M50.65 32.5V15.5M50.65 21.75a6.25 6.25 0 0 1 12.5 0V32.5M63.15 21.75a6.25 6.25 0 0 1 12.5 0V32.5M84.15 24a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0M109.65 32.5V15.5M109.65 22.5a7 7 0 0 1 9.39 -6.58M125.94 24H142.94A8.5 8.5 0 1 0 140.96 29.46" />
      <path stroke-width="2.7" d="M164.86 18.54A8.5 8.5 0 1 0 164.86 29.46M170.16 24a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0M187.16 15.5V32.5M195.06 7V32.5M202.96 7V32.5M224.87 18.54A8.5 8.5 0 1 0 224.87 29.46M230.17 24H247.17A8.5 8.5 0 1 0 245.18 29.46M254.07 32.5V15.5M254.07 22.75a7.25 7.25 0 0 1 14.5 0V32.5M278.37 10V27.5a5 5 0 0 0 5 5h.5M273.87 15.5H284.37M289.67 24H306.67A8.5 8.5 0 1 0 304.68 29.46M313.57 32.5V15.5M313.57 22.5a7 7 0 0 1 9.39 -6.58" />
    </g>
  </svg>
</template>
