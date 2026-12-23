<script setup lang="ts">
import { ref } from 'vue'
import Field from './Field.vue'
import NmccIcon from './NmccIcon.vue'

// The fields that create an account: `/rejoindre` and `/setup` (PRD-85). The caller's form
// lays them out: no wrapper element.
defineProps<{
  /** The e-mail is fixed by an invitation. */
  boundEmail?: boolean
  /** The values are being sent. */
  readonly?: boolean
  errors?: { name?: string, email?: string, password?: string }
}>()

const name = defineModel<string>('name', { required: true })
const email = defineModel<string>('email', { required: true })
const password = defineModel<string>('password', { required: true })

const showPassword = ref(false)
</script>

<template>
  <Field
    v-model="name"
    label="Nom"
    name="name"
    autocomplete="name"
    :readonly="readonly"
    :error="errors?.name"
    required
  />
  <Field
    v-model="email"
    label="Adresse e-mail"
    type="email"
    name="email"
    autocomplete="email"
    :spellcheck="false"
    :readonly="boundEmail || readonly"
    :supporting-text="boundEmail ? 'L’invitation est liée à cette adresse : elle ne peut pas être modifiée.' : undefined"
    :error="errors?.email"
    required
  />
  <Field
    v-model="password"
    label="Mot de passe"
    :type="showPassword ? 'text' : 'password'"
    name="password"
    autocomplete="new-password"
    :spellcheck="false"
    :readonly="readonly"
    supporting-text="8 caractères au minimum."
    :error="errors?.password"
    :minlength="8"
    required
  >
    <template #trailing>
      <button
        type="button"
        class="min-h-control min-w-target flex cursor-pointer items-center justify-center border-0 rounded-control bg-transparent text-system-on-surface-variant state-layer max-md:min-h-target"
        aria-label="Afficher le mot de passe"
        :aria-pressed="showPassword"
        @click="showPassword = !showPassword"
      >
        <NmccIcon name="eye" :size="20" />
      </button>
    </template>
  </Field>
</template>
