<script setup lang="ts">
// One element per entry of design/tokens/component-roles.json, read by scripts/ui-parity-components.mjs.
definePageMeta({ layout: false })
</script>

<template>
  <main class="min-h-screen flex flex-col items-start gap-md bg-system-surface p-md text-system-on-surface">
    <Button data-parity="button.filled">
      button.filled
    </Button>
    <Button variant="tonal" data-parity="button.tonal">
      button.tonal
    </Button>
    <Chip selected data-parity="chip.selected">
      chip.selected
    </Chip>
    <Chip data-parity="chip.unselected">
      chip.unselected
    </Chip>
    <!-- The kit has no Card component: the classes StatTile and the admin cards use. -->
    <div data-parity="card" class="rounded-card bg-system-surface-container p-md text-system-on-surface">
      card
    </div>
    <Banner tone="watch" data-parity="banner.watch">
      banner.watch
    </Banner>
    <Banner tone="error" data-parity="banner.error">
      banner.error
    </Banner>
  </main>
</template>
