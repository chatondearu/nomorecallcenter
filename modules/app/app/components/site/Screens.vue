<script setup lang="ts">
const screens = [
  {
    screen: 'home-contacts',
    title: 'Accueil',
    body: 'L’état de la protection et les derniers appels. Ici en mode « contacts uniquement ».',
    alt: 'Écran Accueil : protection active en mode contacts uniquement, les numéros inconnus sont rejetés.',
  },
  {
    screen: 'journal',
    title: 'Historique',
    body: 'Chaque appel bloqué ou autorisé, avec la raison de la décision. Depuis la fiche d’un appel, autorisez le numéro en un geste.',
    alt: 'Écran Historique : les appels bloqués et autorisés, jour par jour, avec la raison de chaque décision.',
  },
  {
    screen: 'rules',
    title: 'Règles',
    body: 'Trois onglets : bloqués, autorisés et liste partagée. Une règle vaut pour une heure ou pour de bon.',
    alt: 'Écran Règles : les règles de blocage avec leur durée, les onglets Bloqués, Autorisés et Liste partagée, et le bouton Bloquer un numéro.',
  },
  {
    screen: 'stats',
    title: 'Statistiques',
    body: 'Combien d’appels bloqués, et quels débuts de numéro reviennent le plus.',
    alt: 'Écran Statistiques : appels bloqués sur 7 et 30 jours, par jour, et débuts de numéro les plus bloqués.',
  },
] as const

// The strip takes keyboard focus only while it scrolls sideways.
const strip = ref<HTMLElement>()
const scrolls = ref(false)
let observer: ResizeObserver | undefined
onMounted(() => {
  observer = new ResizeObserver(() => {
    scrolls.value = !!strip.value && strip.value.scrollWidth > strip.value.clientWidth
  })
  observer.observe(strip.value!)
})
onBeforeUnmount(() => observer?.disconnect())
</script>

<template>
  <section id="ecrans" class="scroll-mt-lg bg-system-surface-container-low py-[clamp(4.5rem,8vw,8rem)]" aria-labelledby="ecrans-title">
    <div class="site-wrap">
      <header class="site-head !mb-lg">
        <h2 id="ecrans-title" class="site-h2">
          L’application, écran par écran
        </h2>
        <p class="site-lead text-system-on-surface-variant">
          Un état clair, un historique, vos règles et vos chiffres.
        </p>
      </header>
    </div>
    <div ref="strip" class="snap-x snap-mandatory overflow-x-auto focus-visible:!-outline-offset-2" role="region" aria-label="Écrans de l’application" :tabindex="scrolls ? 0 : undefined">
      <ul class="mx-auto w-max flex gap-[clamp(1.25rem,3vw,2.5rem)] px-md pb-xl pt-lg [--w:clamp(13.5rem,19vw,15.5rem)] lg:max-w-6xl lg:w-full md:px-lg lg:justify-between">
        <li v-for="(item, index) in screens" :key="item.screen" class="w-[var(--w)] flex snap-start flex-col gap-sm" :class="index % 2 && 'lg:mt-12'">
          <SitePhone :screen="item.screen" :alt="item.alt" class="mb-md" />
          <h3 class="site-h3">
            {{ item.title }}
          </h3>
          <p class="text-body-md text-system-on-surface-variant">
            {{ item.body }}
          </p>
        </li>
      </ul>
    </div>
  </section>
</template>
