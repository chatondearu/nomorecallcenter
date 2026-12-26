<script setup lang="ts">
import { repoUrl } from '../../utils/links'

// Checked against the code: the app sends the number and its first 8 digits (`EventReporter.kt`)
// for incoming calls (`NmccCallScreeningService.kt`) and for blocked SMS (`SmsFilterReceiver.kt`);
// Android passes contact calls to it only with READ_CONTACTS; the hash is keyed with an instance
// secret (`modules/db/src/events.ts`); reveal records last 12 months (ADR-011).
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
          Le numéro complet, dans votre historique. Votre carnet de contacts n’est pas envoyé. Si vous autorisez
          l’application à le lire, vos contacts passent toujours, sauf ceux que vous bloquez, et leurs appels sont
          analysés, leurs numéros envoyés comme les autres. Avec le filtre SMS de l’APK GitHub, l’expéditeur de
          chaque SMS est aussi comparé à vos contacts, sur le téléphone.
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
          Votre compte, vos règles, les appels reçus et analysés par l’application (pas ceux que vous passez), et les
          expéditeurs des SMS bloqués par son filtre&nbsp;: numéro, issue et heure. Le délai de 90&nbsp;jours se règle sur chaque instance.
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
          Il peut voir les numéros&nbsp;: l’interface les révèle un à la fois et consigne chaque révélation. Les propositions à la liste
          partagée lui sont affichées en entier, sans trace. En envoyant des
          numéros d’essai et en comparant les empreintes, il pourrait aussi en retrouver sans trace. La personne qui gère
          le serveur a accès à la base, où ils sont en clair.
        </p>
      </li>
      <li class="grid gap-sm border-t border-system-outline-variant pt-lg">
        <h3 class="text-label-lg text-system-primary">
          Les autres membres
        </h3>
        <p :class="sample">
          <span>+33 1 99 00 0<span class="text-system-outline" aria-hidden="true">• ••</span></span>
        </p>
        <p class="max-w-[36rem] text-system-on-surface-variant">
          Des totaux, les débuts de numéro les plus fréquents et, pour les 50 derniers appels, leur début, l’heure et le résultat.
          Jamais le compte concerné ni l’empreinte. Ce n’est pas un anonymat&nbsp;: les huit premiers chiffres
          désignent une tranche d’environ mille numéros français.
        </p>
      </li>
    </ul>
  </section>
</template>
