<template>
  <section id="fonctionnement" class="site-wrap scroll-mt-lg" aria-labelledby="fonctionnement-title">
    <header class="site-head">
      <h2 id="fonctionnement-title" class="site-h2">
        Quand un démarcheur appelle
      </h2>
      <p class="site-lead text-system-on-surface-variant">
        Les plateformes d’appels changent de numéro sans arrêt, mais restent dans les mêmes tranches.
        L’application bloque la tranche entière, sans remplacer votre application Téléphone.
      </p>
    </header>

    <ol class="grid gap-xl lg:grid-cols-3">
      <li class="grid content-start gap-md lg:grid-cols-1 md:grid-cols-[18rem_minmax(0,1fr)] md:items-center lg:items-start">
        <div class="overflow-hidden rounded-3xl bg-system-surface-container">
          <svg class="block h-auto w-full text-[13px]" viewBox="0 0 320 220" role="img" aria-label="Un appel entrant, avec son numéro.">
            <circle cx="160" cy="88" r="74" fill="none" class="stroke-system-outline-variant" stroke-width="1.5" />
            <circle cx="160" cy="88" r="56" fill="none" class="stroke-system-outline" stroke-width="1.5" />
            <circle cx="160" cy="88" r="38" class="fill-system-tertiary-container" />
            <use href="#i-call" x="142" y="70" width="36" height="36" class="text-system-on-tertiary-container" />
            <rect x="74" y="162" width="172" height="38" rx="19" class="fill-system-surface-container-lowest" />
            <text x="160" y="186" text-anchor="middle" font-size="15" class="num fill-system-on-surface">+33 1 99 00 01 42</text>
          </svg>
        </div>
        <div class="flex flex-col gap-sm">
          <h3 class="site-h3">
            <span class="num text-system-primary">1</span> Un numéro appelle
          </h3>
          <p class="text-system-on-surface-variant">
            Avant que le téléphone sonne, Android demande son avis à l’application.
          </p>
        </div>
      </li>

      <li class="grid content-start gap-md lg:mt-10 lg:grid-cols-1 md:grid-cols-[18rem_minmax(0,1fr)] md:items-center lg:items-start">
        <div class="overflow-hidden rounded-3xl bg-system-secondary-container">
          <svg class="block h-auto w-full text-[13px]" viewBox="0 0 320 220" role="img" aria-label="Le début du numéro est comparé à trois listes ; la liste ARCEP le reconnaît.">
            <path d="M128 110 C 152 110, 150 50, 174 50" fill="none" class="stroke-system-primary" stroke-width="2" />
            <path d="M128 110 H 174 M128 110 C 152 110, 150 170, 174 170" fill="none" class="stroke-system-outline" stroke-width="1.5" stroke-linecap="round" stroke-dasharray="2 6" />
            <rect x="22" y="91" width="106" height="38" rx="19" class="fill-system-primary" />
            <text x="75" y="115" text-anchor="middle" font-size="15" class="num fill-system-on-primary">+33 1 99…</text>
            <rect x="174" y="29" width="126" height="42" rx="12" class="fill-system-primary-container" />
            <use href="#i-check" x="184" y="41" width="18" height="18" class="text-system-on-primary-container" />
            <text x="208" y="55" class="fill-system-on-primary-container">Liste ARCEP</text>
            <rect x="174" y="89" width="126" height="42" rx="12" class="fill-system-surface-container-lowest" />
            <text x="190" y="115" class="fill-system-on-surface-variant">Liste partagée</text>
            <rect x="174" y="149" width="126" height="42" rx="12" class="fill-system-surface-container-lowest" />
            <text x="190" y="175" class="fill-system-on-surface-variant">Vos règles</text>
          </svg>
        </div>
        <div class="flex flex-col gap-sm">
          <h3 class="site-h3">
            <span class="num text-system-primary">2</span> L’application compare
          </h3>
          <p class="text-system-on-surface-variant">
            Le début du numéro est cherché dans la liste ARCEP, la liste partagée et vos règles. Tout se décide sur le téléphone.
          </p>
        </div>
      </li>

      <li class="grid content-start gap-md lg:mt-20 lg:grid-cols-1 md:grid-cols-[18rem_minmax(0,1fr)] md:items-center lg:items-start">
        <div class="overflow-hidden rounded-3xl bg-system-primary-container">
          <svg class="block h-auto w-full" viewBox="0 0 320 220" role="img" aria-label="Un téléphone protégé, qui reste silencieux.">
            <path d="M40 110 H 84 M52 92 H 84 M52 128 H 84 M236 110 H 280 M236 92 H 268 M236 128 H 268" fill="none" class="stroke-system-on-primary-container" stroke-width="3" stroke-linecap="round" opacity="0.45" />
            <rect x="110" y="22" width="100" height="176" rx="20" class="[fill:light-dark(var(--um3-on-surface),var(--um3-surface-container-lowest))]" />
            <rect x="116" y="28" width="88" height="164" rx="15" class="[fill:light-dark(var(--um3-surface-container-lowest),var(--um3-surface-container-high))]" />
            <BrandMark x="136" y="80" :size="48" />
            <circle cx="210" cy="34" r="20" class="fill-system-primary" />
            <use href="#i-block" x="198" y="22" width="24" height="24" class="text-system-on-primary" />
          </svg>
        </div>
        <div class="flex flex-col gap-sm">
          <h3 class="site-h3">
            <span class="num text-system-primary">3</span> Rejet en silence
          </h3>
          <p class="text-system-on-surface-variant">
            Le téléphone ne sonne pas. L’appel bloqué reste consultable dans l’historique de l’application.
          </p>
        </div>
      </li>
    </ol>
  </section>
</template>
