<script setup lang="ts">
import { repoUrl } from '../../utils/links'

// Checked against the code: the app sends the number and its first 8 digits (`EventReporter.kt`)
// for incoming and outgoing calls and for blocked SMS (`SmsFilterReceiver.kt`); the hash is an
// unsalted SHA-256 (`modules/db/src/events.ts`); reveal records last 12 months (ADR-011).
const sample = 'text-[length:clamp(1.375rem,1.4vw_+_1rem,2rem)] leading-[1.3] num flex flex-wrap items-baseline gap-x-md gap-y-xs'
const tag = 'rounded-lg bg-system-surface-container-high px-sm py-0.5 text-label-lg text-system-on-surface-variant'
</script>

<template>
  <section id="vie-privee" class="site-wrap site-split scroll-mt-lg" aria-labelledby="vie-privee-title">
    <header class="site-head !mb-0 lg:sticky lg:top-xl">
      <h2 id="vie-privee-title" class="site-h2">
        Vie privée&nbsp;: qui voit quoi
      </h2>
      <p class="site-lead text-system-on-surface-variant">
        Aucun service central&nbsp;: l’application n’échange qu’avec votre instance, le serveur dont vous saisissez l’adresse.
        Voici le même appel, vu par chacun.
      </p>
      <p>
        Le code est libre&nbsp;: chacun peut vérifier ce qui est envoyé.
        <a class="site-link" :href="repoUrl">Lire le code source</a>
      </p>
    </header>

    <ul>
      <li class="grid gap-sm pb-lg">
        <h3 class="text-label-lg text-system-primary">
          Vous, sur votre téléphone
        </h3>
        <p :class="sample">
          +33 1 99 00 01 42
        </p>
        <p class="max-w-[36rem] text-system-on-surface-variant">
          Le numéro complet, dans votre historique. Votre carnet de contacts n’est pas envoyé&nbsp;; les numéros de vos appels, contacts compris, le sont.
        </p>
      </li>
      <li class="grid gap-sm border-t border-system-outline-variant py-lg">
        <h3 class="text-label-lg text-system-primary">
          Votre instance
        </h3>
        <p :class="sample">
          <span>+33 1 99 00 01 42</span>
          <small :class="tag">supprimé après 90 jours</small>
        </p>
        <p class="max-w-[36rem] text-system-on-surface-variant">
          Votre compte, vos règles, les appels analysés par l’application, entrants comme sortants, et les expéditeurs
          des SMS bloqués par son filtre&nbsp;: numéro, issue et heure. Le délai de 90&nbsp;jours se règle sur chaque instance.
          La trace d’une révélation (membre et début du numéro) est gardée 12&nbsp;mois.
        </p>
      </li>
      <li class="grid gap-sm border-t border-system-outline-variant py-lg">
        <h3 class="text-label-lg text-system-primary">
          L’administrateur de l’instance
        </h3>
        <p :class="sample">
          <span>+33 1 99 00 0<span class="text-system-outline" aria-hidden="true">• ••</span></span>
          <small :class="tag" class="font-mono">9f2c41d0…</small>
          <small :class="tag">compte du membre</small>
        </p>
        <p class="max-w-[36rem] text-system-on-surface-variant">
          Le compte, l’heure, les huit premiers chiffres du numéro et une empreinte.
          Il peut révéler un numéro à la fois&nbsp;; chaque révélation est consignée.
        </p>
      </li>
      <li class="grid gap-sm border-t border-system-outline-variant pt-lg">
        <h3 class="text-label-lg text-system-primary">
          Les autres membres
        </h3>
        <p :class="sample">
          <span>+33 1 99 00 0<span class="text-system-outline" aria-hidden="true">• ••</span></span>
          <small :class="tag" class="font-mono">9f2c41d0…</small>
        </p>
        <p class="max-w-[36rem] text-system-on-surface-variant">
          Des totaux, les débuts de numéro les plus fréquents et, pour les appels récents, leur début et leur empreinte.
          Jamais le compte concerné. Ce n’est pas un anonymat&nbsp;: avec ce début et cette empreinte,
          un numéro peut être retrouvé par essais.
        </p>
      </li>
    </ul>
  </section>
</template>
