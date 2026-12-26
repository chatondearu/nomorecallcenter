<script setup lang="ts">
const durations = ['1 h', '24 h', '7 j', '30 j', 'Permanent']
const cell = 'flex flex-col gap-3 rounded-3xl p-[clamp(1.5rem,3vw,2.5rem)]'
const node = 'min-h-16 flex flex-wrap items-center gap-x-md gap-y-sm rounded-2xl px-lg py-3 text-system-on-surface site-lift'
</script>

<template>
  <section id="listes" class="site-wrap scroll-mt-lg" aria-labelledby="listes-title">
    <header class="site-head">
      <h2 id="listes-title" class="site-h2">
        Une liste qui s’améliore à plusieurs
      </h2>
      <p class="site-lead text-system-on-surface-variant">
        Trois sources décident d’un appel&nbsp;: la liste partagée de votre instance, la liste ARCEP et vos propres règles.
      </p>
    </header>

    <div class="grid gap-md lg:grid-cols-[minmax(0,1.15fr)_minmax(0,1fr)]">
      <article :class="cell" class="bg-system-primary-container text-system-on-primary-container lg:row-span-2">
        <h3 class="site-h3">
          Liste partagée
        </h3>
        <p class="max-w-[34rem]">
          Un membre repère un numéro et le propose. Un administrateur approuve ou rejette.
          Une fois approuvé, le numéro est bloqué pour tous les membres de l’instance.
        </p>
        <ol class="mt-auto flex flex-col items-start gap-sm pt-lg">
          <li :class="node">
            <strong class="num">+33 5 36 49…</strong>
            <StatusPill tone="watch">
              Proposé par un membre
            </StatusPill>
          </li>
          <li class="ml-lg" aria-hidden="true">
            <NmccIcon name="chevron" class="rotate-90" />
          </li>
          <li :class="node" class="ml-md">
            <strong class="num">+33 5 36 49…</strong>
            <StatusPill tone="allowed">
              <template #icon>
                <NmccIcon name="check" :size="14" />
              </template>
              Approuvé
            </StatusPill>
          </li>
          <li class="ml-10" aria-hidden="true">
            <NmccIcon name="chevron" class="rotate-90" />
          </li>
          <li :class="node" class="ml-xl">
            <span class="flex text-system-primary" aria-hidden="true">
              <NmccIcon v-for="n in 3" :key="n" name="call" />
            </span>
            <StatusPill tone="blocked">
              <template #icon>
                <NmccIcon name="block" :size="14" />
              </template>
              Bloqué pour tous
            </StatusPill>
          </li>
        </ol>
      </article>

      <article :class="cell" class="bg-system-surface-container">
        <h3 class="site-h3">
          Liste ARCEP
        </h3>
        <p class="max-w-[34rem] text-system-on-surface-variant">
          Fournie avec l’application, d’après le plan de numérotation publié par l’ARCEP.
          Une entrée couvre une tranche entière, et elle fonctionne même sans instance.
        </p>
        <p class="mt-auto num pt-lg text-[length:clamp(2rem,2.4vw_+_1.25rem,3rem)] font-medium leading-[1.2]" aria-hidden="true">
          <b class="rounded-lg bg-system-primary px-[0.2em] font-medium text-system-on-primary">08 92</b>
          <span class="text-system-outline">•• •• ••</span>
        </p>
      </article>

      <article :class="cell" class="bg-system-secondary-container text-system-on-secondary-container">
        <h3 class="site-h3">
          Vos règles
        </h3>
        <p class="max-w-[34rem]">
          Bloquez ou autorisez un numéro, ou un début de numéro, pour la durée de votre choix.
          Une autorisation l’emporte toujours sur un blocage. Un numéro pris dans une tranche bloquée
          s’autorise depuis l’historique ou depuis l’onglet «&nbsp;Autorisés&nbsp;» des règles.
        </p>
        <!-- The presets of the app, shown as chips. Not controls. -->
        <ul class="mt-auto flex flex-wrap gap-sm pt-lg" aria-label="Durées proposées">
          <li v-for="duration in durations" :key="duration" class="min-h-8 inline-flex items-center border rounded-full px-3 text-label-lg [border-color:color-mix(in_srgb,currentColor_45%,transparent)]">
            {{ duration }}
          </li>
        </ul>
      </article>
    </div>

    <p class="mt-lg max-w-[44rem] text-system-on-surface-variant">
      Deux modes au choix. Par défaut, vos contacts sonnent toujours&nbsp;; avec l’accès aux contacts, ceux que vous bloquez vous-même sont rejetés.
      En mode «&nbsp;Contacts uniquement&nbsp;», qui demande cet accès, seuls vos contacts et les numéros autorisés sonnent.
      Un réglage à part rejette les numéros masqués.
    </p>
    <p class="mt-md max-w-[44rem] text-system-on-surface-variant">
      APK GitHub uniquement&nbsp;: avec le filtre SMS et l’accès aux contacts, les SMS de vos contacts passent, sauf ceux des numéros que vous bloquez.
      La version Google Play ne filtre pas les SMS.
    </p>
  </section>
</template>
