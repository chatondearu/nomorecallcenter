<script setup lang="ts">
import {
  DialogClose,
  DialogContent,
  DialogDescription,
  DialogOverlay,
  DialogPortal,
  DialogRoot,
  DialogTitle,
} from 'reka-ui'
import Button from './Button.vue'

withDefaults(defineProps<{
  /** The question, naming the object: "Bloquer +33 1 99… pour tous les membres ?" */
  title: string
  /** The verb of the action, repeated from the title: "Approuver et bloquer". Never "OK". */
  confirmLabel: string
  cancelLabel?: string
  /** The action destroys or revokes something. */
  danger?: boolean
  busy?: boolean
}>(), {
  cancelLabel: 'Annuler',
})

// The caller closes the dialog once its action has succeeded.
const emit = defineEmits<{ confirm: [] }>()

const open = defineModel<boolean>('open', { default: false })
</script>

<template>
  <DialogRoot v-model:open="open">
    <DialogPortal>
      <DialogOverlay class="fixed inset-0 z-40 bg-scrim" />
      <!-- A running action cannot be cancelled: Escape, outside clicks and "cancel" wait for it. -->
      <DialogContent
        class="fixed left-1/2 top-1/2 z-50 w-[min(100%-2rem,28rem)] rounded-lg bg-system-surface-container-high p-lg text-system-on-surface shadow-elevation-3 -translate-x-1/2 -translate-y-1/2"
        @escape-key-down="busy && $event.preventDefault()"
        @interact-outside="busy && $event.preventDefault()"
      >
        <DialogTitle class="text-headline-sm">
          {{ title }}
        </DialogTitle>
        <!-- Default slot: what the action does, in one or two sentences. -->
        <!-- A `div`: the slot may hold several paragraphs and a banner. -->
        <DialogDescription as="div" class="mt-md text-system-on-surface-variant">
          <slot />
        </DialogDescription>
        <div class="mt-lg flex flex-wrap justify-end gap-sm">
          <DialogClose as-child>
            <Button variant="text" :disabled="busy">
              {{ cancelLabel }}
            </Button>
          </DialogClose>
          <Button :variant="danger ? 'danger' : 'filled'" :busy="busy" @click="emit('confirm')">
            {{ confirmLabel }}
          </Button>
        </div>
      </DialogContent>
    </DialogPortal>
  </DialogRoot>
</template>
