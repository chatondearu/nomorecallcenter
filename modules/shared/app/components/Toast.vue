<script setup lang="ts">
import {
  ToastAction,
  ToastDescription,
  ToastProvider,
  ToastRoot,
  ToastViewport,
} from 'reka-ui'
import { useToast } from '../composables/useToast'
import Button from './Button.vue'

// Mount once, in the layout. Pages call `useToast().show({ text, undo })`.
const { toasts, dismiss } = useToast()
</script>

<template>
  <ToastProvider>
    <ToastRoot
      v-for="toast in toasts"
      :key="toast.id"
      :duration="toast.undo ? 10000 : 5000"
      class="min-h-12 max-w-[min(100%,36rem)] w-fit flex pointer-events-auto items-center gap-md rounded-sm bg-system-inverse-surface py-xs pl-md pr-xs text-system-inverse-on-surface shadow-elevation-3"
      @update:open="(open: boolean) => { if (!open) dismiss(toast.id) }"
    >
      <ToastDescription class="flex-1 py-sm">
        {{ toast.text }}
      </ToastDescription>
      <!-- Activating the action also closes the toast. -->
      <ToastAction v-if="toast.undo" as-child alt-text="Annuler la dernière action" @click="toast.undo()">
        <Button variant="text" size="sm" class="!text-system-inverse-primary">
          Annuler
        </Button>
      </ToastAction>
    </ToastRoot>
    <ToastViewport class="pointer-events-none fixed inset-x-md bottom-md z-50 m-0 flex flex-col list-none items-center gap-sm p-0" />
  </ToastProvider>
</template>
