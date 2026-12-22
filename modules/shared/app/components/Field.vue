<script setup lang="ts">
import { computed, useId } from 'vue'

const props = withDefaults(defineProps<{
  label: string
  type?: 'text' | 'email' | 'url' | 'number' | 'password'
  name?: string
  autocomplete?: string
  inputmode?: 'text' | 'numeric' | 'email' | 'url' | 'decimal'
  spellcheck?: boolean
  placeholder?: string
  supportingText?: string
  /** Replaces the supporting text and marks the input invalid. */
  error?: string
  /** Id given to the message, so that another field can point at it. */
  messageId?: string
  /** Id of a message shown elsewhere that this input is invalid for. */
  invalidBy?: string
  required?: boolean
  minlength?: number
  /** A value the page fixes (an e-mail bound to an invitation): it must not look editable. */
  readonly?: boolean
  disabled?: boolean
}>(), {
  type: 'text',
})

const model = defineModel<string>({ required: true })

const id = useId()
const supportId = computed(() => props.messageId || `${id}-support`)
const message = computed(() => props.error || props.supportingText)
const invalid = computed(() => Boolean(props.error || props.invalidBy))

// Not `v-model` on the input: with `type="number"` Vue would cast the value to a number.
function onInput(event: Event) {
  const target = event.target
  if (target instanceof HTMLInputElement)
    model.value = target.value
}

// One state at a time, so two border colours never compete in the cascade.
const stateClass = computed(() => {
  if (props.disabled)
    return 'border-disabled text-disabled'
  if (invalid.value)
    return 'border-system-error bg-system-surface-container-lowest text-system-on-surface shadow-[inset_0_0_0_1px_var(--um3-error)]'
  if (props.readonly)
    return 'border-system-outline-variant bg-system-surface-container text-system-on-surface'
  return 'border-system-outline bg-system-surface-container-lowest text-system-on-surface hover:border-system-on-surface focus-visible:border-system-primary'
})
</script>

<template>
  <div class="flex flex-col gap-xs">
    <label
      :for="id"
      class="text-label-lg"
      :class="invalid ? 'text-system-error' : 'text-system-on-surface'"
    >
      {{ label }}
    </label>
    <div class="relative flex items-center">
      <input
        :id="id"
        :value="model"
        :type="type"
        :name="name"
        :autocomplete="autocomplete"
        :inputmode="inputmode"
        :spellcheck="spellcheck"
        :placeholder="placeholder"
        :required="required"
        :minlength="minlength"
        :readonly="readonly"
        :disabled="disabled"
        :aria-describedby="invalidBy ?? (message ? supportId : undefined)"
        :aria-invalid="invalid ? 'true' : undefined"
        class="min-h-control w-full border rounded-control px-3 placeholder:text-system-on-surface-variant max-md:min-h-target"
        :class="[stateClass, $slots.trailing ? 'pr-12' : '']"
        @input="onInput"
      >
      <!-- Trailing icon button: password visibility, clear. -->
      <div v-if="$slots.trailing" class="absolute right-0 flex">
        <slot name="trailing" />
      </div>
    </div>
    <p
      v-if="message"
      :id="supportId"
      class="text-body-sm"
      :class="error ? 'text-system-error' : 'text-system-on-surface-variant'"
    >
      {{ message }}
    </p>
  </div>
</template>
