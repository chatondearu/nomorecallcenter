<script setup lang="ts">
// Phone mockup around a screen of `public/screens/`. Sized by `--w`, set on a parent.
defineProps<{
  /** File name without the theme suffix. */
  screen: string
  alt: string
  /** Above the fold: loaded at once. */
  eager?: boolean
}>()
</script>

<template>
  <div class="w-[var(--w)] flex-none rounded-[calc(var(--w)*0.15)] p-[calc(var(--w)*0.03)] [background:light-dark(var(--um3-on-surface),var(--um3-surface-container-lowest))] [box-shadow:0_0_0_1px_light-dark(transparent,var(--um3-outline))]">
    <div class="flex flex-col overflow-hidden rounded-[calc(var(--w)*0.12)] bg-system-surface">
      <div class="h-[calc(var(--w)*0.09)] flex items-center px-[calc(var(--w)*0.075)] num text-[length:calc(var(--w)*0.038)] text-system-on-surface" aria-hidden="true">
        14:02
      </div>
      <picture>
        <source :srcset="`/screens/${screen}-dark.png`" media="(prefers-color-scheme: dark)">
        <img
          class="block h-auto w-full"
          :src="`/screens/${screen}-light.png`"
          width="824"
          height="1830"
          :loading="eager ? 'eager' : 'lazy'"
          :alt="alt"
        >
      </picture>
      <div class="h-[calc(var(--w)*0.055)] grid place-items-center bg-system-surface-container" aria-hidden="true">
        <span class="h-[calc(var(--w)*0.012)] w-[30%] rounded-full bg-system-on-surface opacity-70" />
      </div>
    </div>
  </div>
</template>
