<!--
  Derived from design/prototypes/brand/icons.svg: the content of the four "ill-*" symbols,
  copied line for line (brand.test.ts compares them). Edit the SVG first, then this file.
  Role variables only, so a scene follows light and dark without a second drawing.
-->
<script setup lang="ts">
import type { NmccIllustrationName } from '../utils/brand'

// Always decorative: the title and the sentence of the empty state carry the meaning.
// `width` in px; the scene keeps its 5:4 ratio and never overflows its container.
withDefaults(defineProps<{
  name: NmccIllustrationName
  width?: number
}>(), {
  width: 200,
})
</script>

<template>
  <svg
    class="h-auto max-w-full shrink-0"
    viewBox="0 0 200 160"
    :width="width"
    :height="width * 0.8"
    aria-hidden="true"
  >
    <template v-if="name === 'calm'">
      <path d="M52 148V78a48 48 0 0 1 96 0v70z" style="fill: var(--um3-secondary-container)"/><g fill="none" stroke-width="2.5" stroke-linecap="round" style="stroke: var(--um3-outline)"><path d="M26 92a14 14 0 0 1 0 20M35 85a24 24 0 0 1 0 34M174 92a14 14 0 0 0 0 20M165 85a24 24 0 0 0 0 34"/></g><circle cx="15" cy="102" r="3.5" style="fill: var(--um3-outline)"/><circle cx="185" cy="102" r="3.5" style="fill: var(--um3-outline)"/><rect x="78" y="62" width="44" height="80" rx="10" style="fill: var(--um3-primary)"/><path d="M92 71h16" fill="none" stroke-width="2.5" stroke-linecap="round" opacity=".5" style="stroke: var(--um3-on-primary)"/><g transform="translate(100 106) scale(.72) translate(-24.2 -23.6)"><path d="M13.3 34.4V16.9M13.3 26.9a8.5 8.5 0 0 1 17 0V34.4" fill="none" stroke-width="6.5" stroke-linecap="round" stroke-linejoin="round" style="stroke: var(--um3-on-primary)"/><circle cx="34.5" cy="13.7" r="3.9" stroke-width="1.3" style="fill: var(--brand-tilleul); stroke: var(--um3-on-primary)"/></g><path d="M20 148h160" fill="none" stroke-width="2.5" stroke-linecap="round" style="stroke: var(--um3-outline-variant)"/>
    </template>
    <template v-else-if="name === 'repos'">
      <path d="M52 148V78a48 48 0 0 1 96 0v70z" style="fill: var(--um3-secondary-container)"/><path d="M52 148v-20c16-9 31-9 47-2s32 7 49-3v25z" style="fill: var(--um3-primary-container)"/><circle cx="124" cy="68" r="9" style="fill: var(--brand-tilleul)"/><g fill="none" stroke-linecap="round" stroke-linejoin="round" style="stroke: var(--um3-primary)"><path d="M80 124a20 20 0 0 1 40 0" stroke-width="8"/><path d="M75 126h11M114 126h11" stroke-width="10"/></g><path d="M20 148h160" fill="none" stroke-width="2.5" stroke-linecap="round" style="stroke: var(--um3-outline-variant)"/>
    </template>
    <template v-else-if="name === 'regles'">
      <path d="M52 148V78a48 48 0 0 1 96 0v70z" style="fill: var(--um3-secondary-container)"/><rect x="66" y="62" width="68" height="22" rx="8" style="fill: var(--um3-surface-container-lowest)"/><circle cx="78" cy="73" r="3.5" style="fill: var(--um3-primary)"/><path d="M88 73h34" fill="none" stroke-width="3" stroke-linecap="round" style="stroke: var(--um3-primary)"/><g fill="none" stroke-width="2" stroke-linecap="round" stroke-dasharray="1 6" style="stroke: var(--um3-outline)"><rect x="66" y="90" width="68" height="22" rx="8"/><rect x="66" y="118" width="68" height="22" rx="8"/></g><circle cx="136" cy="60" r="11" style="fill: var(--brand-tilleul)"/><path d="M136 55v10M131 60h10" fill="none" stroke-width="2.5" stroke-linecap="round" style="stroke: var(--brand-pine)"/><path d="M20 148h160" fill="none" stroke-width="2.5" stroke-linecap="round" style="stroke: var(--um3-outline-variant)"/>
    </template>
    <template v-else>
      <path d="M52 148V78a48 48 0 0 1 96 0v70z" style="fill: var(--um3-secondary-container)"/><path d="M38 118h124" fill="none" stroke-width="2.5" stroke-linecap="round" stroke-dasharray="1 7" style="stroke: var(--um3-outline)"/><circle cx="38" cy="118" r="11" style="fill: var(--um3-primary-container)"/><circle cx="162" cy="118" r="11" style="fill: var(--um3-primary-container)"/><circle cx="38" cy="118" r="3.5" style="fill: var(--um3-on-primary-container)"/><circle cx="162" cy="118" r="3.5" style="fill: var(--um3-on-primary-container)"/><rect x="78" y="88" width="44" height="44" rx="12" style="fill: var(--um3-primary)"/><g transform="translate(100 110) scale(.72) translate(-24.2 -23.6)"><path d="M13.3 34.4V16.9M13.3 26.9a8.5 8.5 0 0 1 17 0V34.4" fill="none" stroke-width="6.5" stroke-linecap="round" stroke-linejoin="round" style="stroke: var(--um3-on-primary)"/><circle cx="34.5" cy="13.7" r="3.9" stroke-width="1.3" style="fill: var(--brand-tilleul); stroke: var(--um3-on-primary)"/></g><path d="M20 148h160" fill="none" stroke-width="2.5" stroke-linecap="round" style="stroke: var(--um3-outline-variant)"/>
    </template>
  </svg>
</template>
