<script setup lang="ts">
// The card owns its French copy. A caller only names the screening mode.
withDefaults(defineProps<{
  active?: boolean
  /** Mode line: "Contacts uniquement : les numéros inconnus sont rejetés". */
  mode?: string
}>(), {
  active: true,
})
</script>

<template>
  <!-- The brand moment: primary, not primary-container (ADR-009, amendment 2026-12-21). -->
  <article
    class="flex flex-wrap items-center gap-x-md gap-y-xs rounded-lg px-md py-lg"
    :class="active
      ? 'bg-system-primary text-system-on-primary'
      : 'bg-system-error-container text-system-on-error-container'"
  >
    <span v-if="$slots.icon" class="h-10 w-10 flex shrink-0 items-center justify-center" aria-hidden="true">
      <slot name="icon" />
    </span>
    <div class="min-w-0 flex-1">
      <p class="text-title-lg">
        {{ active ? 'Protection active' : 'Protection inactive' }}
      </p>
      <p class="text-body-md">
        {{ mode ?? (active
          ? 'Rejet silencieux des numéros bloqués'
          : 'Le filtrage d’appels n’est pas activé sur ce téléphone.') }}
      </p>
    </div>
    <!--
      The card is already filled, so its button inverts to stay the single primary action.
      `!`: these classes have the specificity of the button's own colour classes.
    -->
    <div
      v-if="$slots.action"
      class="mt-sm w-full"
      :class="active
        ? '[&>*]:!bg-system-on-primary [&>*]:!text-system-primary'
        : '[&>*]:!bg-system-error [&>*]:!text-system-on-error'"
    >
      <slot name="action" />
    </div>
  </article>
</template>
