<script setup lang="ts">
import { ref, useId, watch } from 'vue'
import Button from './Button.vue'

const props = withDefaults(defineProps<{
  label: string
  /** Read-only value: an instance address, an invitation link. */
  value: string
  actionLabel?: string
  copiedText?: string
  /** Manual fallback: the clipboard is refused on a plain-HTTP LAN instance. */
  failedText?: string
}>(), {
  actionLabel: 'Copier',
  copiedText: 'Copié.',
  failedText: 'La copie a échoué. Sélectionnez le texte, puis copiez-le à la main.',
})

const labelId = useId()
const state = ref<'idle' | 'copied' | 'failed'>('idle')

watch(() => props.value, () => {
  state.value = 'idle'
})

async function copy() {
  try {
    await navigator.clipboard.writeText(props.value)
    state.value = 'copied'
  }
  catch {
    state.value = 'failed'
  }
}
</script>

<template>
  <div class="flex flex-col gap-xs">
    <span :id="labelId" class="text-label-lg text-system-on-surface">{{ label }}</span>
    <!-- In a narrow container the action wraps under the value instead of breaking it mid-word. -->
    <div
      role="group"
      :aria-labelledby="labelId"
      class="min-h-control flex flex-wrap items-stretch overflow-hidden border border-system-outline-variant rounded-control bg-system-surface-container"
    >
      <output class="min-w-0 flex-[999_1_14rem] select-all self-center break-anywhere px-3 py-sm font-mono text-system-on-surface num">{{ value }}</output>
      <Button variant="tonal" class="flex-[1_0_auto] !rounded-none" @click="copy">
        <slot name="icon" />
        {{ actionLabel }}
      </Button>
    </div>
    <!-- Always rendered: a live region must exist before its text changes. -->
    <p
      role="status"
      class="min-h-4 text-body-sm"
      :class="state === 'failed' ? 'text-system-error' : 'text-system-on-surface-variant'"
    >
      {{ state === 'copied' ? copiedText : state === 'failed' ? failedText : '' }}
    </p>
  </div>
</template>
