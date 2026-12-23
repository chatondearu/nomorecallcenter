<script setup lang="ts">
const facts = [
  { icon: 'call', title: 'Pour Android 10 et plus', body: 'Fonctionne sans services Google.' },
  { icon: 'group', title: 'Une liste tenue à plusieurs', body: 'Les membres proposent, un administrateur valide.' },
  { icon: 'shield', title: 'Aucun service central', body: 'L’application ne parle qu’au serveur que vous choisissez.' },
  { icon: 'open', title: 'Libre et auto-hébergeable', body: 'Code ouvert, licence AGPL-3.0.' },
] as const
</script>

<template>
  <section class="site-wrap grid items-center gap-xl pt-lg lg:grid-cols-[minmax(0,1.1fr)_minmax(0,0.9fr)] lg:gap-16 lg:pt-xl" aria-labelledby="hero-title">
    <div class="flex flex-col items-start gap-lg">
      <p class="inline-flex items-center gap-sm text-label-lg text-system-primary">
        <NmccIcon name="call" :size="18" />
        Bloqueur d’appels libre pour Android
      </p>
      <h1 id="hero-title" class="site-display">
        <span class="block">Ils appellent.</span>
        <span class="block text-system-primary">Rien ne sonne.</span>
      </h1>
      <p class="max-w-[34rem] site-lead text-system-on-surface-variant">
        Les appels de démarchage sont rejetés en silence, grâce à une liste de blocage partagée et à vos propres règles.
      </p>
      <div class="flex flex-wrap items-center gap-3">
        <Button href="#obtenir" class="site-btn-lg">
          Obtenir l’application
          <NmccIcon name="chevron" :size="18" />
        </Button>
        <Button href="#heberger" variant="outlined" class="site-btn-lg">
          Héberger une instance
        </Button>
      </div>
    </div>

    <figure class="relative h-[27rem] grid justify-items-center [--w:15rem] lg:h-[38rem] md:h-[34rem] lg:[--w:19.5rem] md:[--w:18rem]">
      <!-- The arch holds the phone and crops its lower part. -->
      <div class="h-full w-[min(100%,calc(var(--w)*1.6))] flex justify-center overflow-hidden rounded-b-3xl rounded-t-full bg-system-primary-container pt-[calc(var(--w)*0.32)]">
        <SitePhone
          screen="home"
          eager
          alt="Écran d’accueil de l’application : protection active, rejet silencieux des numéros bloqués, puis les trois derniers appels filtrés."
        />
      </div>
      <!-- The first journal row of the screen, pulled out of the phone. -->
      <figcaption class="absolute bottom-xl left-0 flex items-center gap-3 border border-system-outline-variant rounded-2xl py-3 pl-3 pr-md text-body-md site-lift">
        <span class="h-10 w-10 flex items-center justify-center rounded-full bg-system-status-blocked-container text-system-on-status-blocked-container">
          <NmccIcon name="block" />
        </span>
        <span>
          <strong class="block num text-title-md">+33&nbsp;1&nbsp;99&nbsp;00&nbsp;01&nbsp;42</strong>
          Bloqué · Liste ARCEP
        </span>
        <time datetime="14:02" class="ml-sm text-label-md text-system-on-surface-variant">14:02</time>
      </figcaption>
    </figure>
  </section>

  <section class="site-wrap" aria-label="En bref">
    <ul class="grid grid-cols-[repeat(auto-fit,minmax(min(100%,15rem),1fr))] gap-x-xl gap-y-lg border-t border-system-outline-variant pt-xl">
      <li v-for="fact in facts" :key="fact.title" class="grid grid-cols-[auto_1fr] content-start gap-x-3 gap-y-xs">
        <NmccIcon :name="fact.icon" class="row-span-2 text-system-primary" />
        <strong class="text-title-md">{{ fact.title }}</strong>
        <span class="text-body-md text-system-on-surface-variant">{{ fact.body }}</span>
      </li>
    </ul>
  </section>
</template>
