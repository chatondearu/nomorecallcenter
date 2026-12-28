<script setup lang="ts">
import { latestReleaseUrl, repoUrl } from '../../utils/links'

const instanceUrl = useInstanceUrl()
const badge = 'h-8 w-8 flex flex-none items-center justify-center rounded-full bg-system-secondary-container text-label-lg text-system-on-secondary-container'
const outlined = '!border-system-on-primary-container !text-system-on-primary-container'
</script>

<template>
  <section id="obtenir" class="site-wrap scroll-mt-lg" aria-labelledby="obtenir-title">
    <div class="grid gap-xl rounded-3xl bg-system-primary-container p-[clamp(1.5rem,5vw,4rem)] text-system-on-primary-container lg:grid-cols-[minmax(0,1.2fr)_minmax(0,1fr)] lg:items-center lg:gap-16">
      <div class="flex flex-col items-start gap-lg">
        <h2 id="obtenir-title" class="site-h2">
          Un téléphone silencieux, un contrôle limpide.
        </h2>
        <p class="site-lead">
          Pour Android 10 ou plus récent. En attendant Google Play, l’application s’installe avec son APK&nbsp;:
          Android vous demandera d’autoriser l’installation.
        </p>
        <Button :href="latestReleaseUrl" class="site-btn-lg">
          Télécharger l’APK
        </Button>
        <p class="text-body-md">
          Le lien mène à la dernière version stable, publiée sur GitHub.
        </p>
        <p class="rounded-full border border-solid border-system-on-primary-container px-md py-xs text-label-lg">
          Bientôt sur Google Play
        </p>
        <div class="flex flex-wrap items-center gap-3">
          <Button variant="outlined" :href="repoUrl" :class="outlined">
            Voir sur GitHub
          </Button>
          <Button variant="outlined" href="#heberger" :class="outlined">
            Héberger une instance
          </Button>
        </div>
        <p>Sans instance, l’application filtre déjà avec la liste ARCEP et vos règles, sur ce seul téléphone.</p>
      </div>

      <!-- This page is also the root of every instance: the address a member types into the app. -->
      <div class="min-w-0 flex flex-col gap-md rounded-2xl bg-system-surface p-lg text-system-on-surface">
        <h3 class="site-h3">
          Vous avez reçu une invitation&nbsp;?
        </h3>
        <ol class="flex flex-col gap-lg">
          <li class="flex gap-3">
            <span :class="badge" aria-hidden="true">1</span>
            <p>Ouvrez le lien d’invitation et créez votre compte.</p>
          </li>
          <li class="flex gap-3">
            <span :class="badge" aria-hidden="true">2</span>
            <div class="min-w-0 flex flex-1 flex-col gap-sm">
              <p>Dans l’application, ouvrez Paramètres puis «&nbsp;Connecter une instance&nbsp;» et collez cette adresse.</p>
              <CopyField
                label="Adresse de l’instance"
                :value="instanceUrl"
                action-label="Copier l’adresse"
                copied-text="Adresse copiée."
                failed-text="La copie a échoué. Sélectionnez l’adresse à la main."
              />
            </div>
          </li>
          <li class="flex gap-3">
            <span :class="badge" aria-hidden="true">3</span>
            <p>Activez le filtrage d’appels quand Android le propose. L’accueil indique alors «&nbsp;Protection active&nbsp;».</p>
          </li>
        </ol>
      </div>
    </div>
  </section>
</template>
