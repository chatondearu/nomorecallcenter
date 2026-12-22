<script setup lang="ts">
import { resolveComponent } from 'vue'

const props = withDefaults(defineProps<{
  variant?: 'filled' | 'tonal' | 'outlined' | 'text' | 'danger' | 'danger-text'
  /** `sm` is 36 px, for a table row, a banner or a toast. */
  size?: 'md' | 'sm'
  type?: 'button' | 'submit'
  disabled?: boolean
  /** An action runs: the label stays readable and activation is ignored. */
  busy?: boolean
  /** Internal route: renders a NuxtLink, which ignores `disabled` and still navigates while `busy`. */
  to?: string
  /** External address: renders a plain link. */
  href?: string
}>(), {
  variant: 'filled',
  size: 'md',
  type: 'button',
})

// Each variant names its border colour: two border classes on one element would let the
// stylesheet order pick the winner.
const variants = {
  'filled': 'border-transparent bg-system-primary text-system-on-primary disabled:bg-disabled',
  'tonal': 'border-transparent bg-system-secondary-container text-system-on-secondary-container disabled:bg-disabled',
  'outlined': 'border-system-outline text-system-primary',
  'text': 'border-transparent text-system-primary',
  'danger': 'border-transparent bg-system-error text-system-on-error disabled:bg-disabled',
  'danger-text': 'border-transparent text-system-error',
} as const

// Resolved once: a button does not turn into a link during its life.
const tag = props.to ? resolveComponent('NuxtLink') : props.href ? 'a' : 'button'
const isButton = tag === 'button'

function onClick(event: MouseEvent) {
  // `pointer-events` stops the mouse; this stops Enter and Space on the focused control.
  if (props.busy) {
    event.preventDefault()
    event.stopImmediatePropagation()
  }
}
</script>

<template>
  <component
    :is="tag"
    :to="to"
    :href="href"
    :type="isButton ? type : undefined"
    :disabled="isButton ? disabled : undefined"
    :aria-busy="busy || undefined"
    class="inline-flex cursor-pointer items-center justify-center gap-sm whitespace-nowrap border rounded-control text-label-lg no-underline transition-colors state-layer aria-busy:pointer-events-none disabled:cursor-not-allowed disabled:border-transparent disabled:text-disabled disabled:[background-image:none] max-md:min-h-target"
    :class="[
      variants[variant],
      size === 'sm' ? 'min-h-9' : 'min-h-control',
      size === 'sm' || variant === 'text' || variant === 'danger-text' ? 'px-3' : 'px-md',
    ]"
    @click="onClick"
  >
    <span
      v-if="busy"
      class="h-4 w-4 animate-spin border-2 rounded-full [border-color:currentColor_transparent_currentColor_currentColor]"
      aria-hidden="true"
    />
    <slot />
  </component>
</template>
