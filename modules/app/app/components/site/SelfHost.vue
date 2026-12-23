<script setup lang="ts">
import { deploymentDocUrl, repoUrl } from '../../utils/links'

const steps = [
  { title: 'Lancez les services', body: 'Postgres et l’API démarrent avec Docker Compose.' },
  { title: 'Créez le premier compte', body: 'Sur une instance vide, il devient administrateur. Ensuite, on n’entre que sur invitation.' },
  { title: 'Invitez et modérez', body: 'Dans l’interface d’administration, créez les invitations, approuvez ou rejetez les propositions, suivez l’activité.' },
]

// The "Full self-host smoke" of doc/deployment.md, after a clone.
const quickstart = `# Le code, puis les outils de migration
git clone ${repoUrl}
cd nomorecallcenter
pnpm install

# AVANT le premier lancement : dans .env, changez POSTGRES_PASSWORD,
# BETTER_AUTH_SECRET, NUMBER_HASH_SECRET et le mot de passe dans DATABASE_URL
cp .env.example .env
\${EDITOR:-nano} .env

# Postgres et l’API
docker compose up -d --build
curl -fsS http://127.0.0.1:3000/api/health

# Le schéma, puis la liste ARCEP
export DATABASE_URL=postgresql://nmcc:VOTRE_MOT_DE_PASSE@localhost:5432/nmcc
pnpm db:migrate
pnpm lists:seed

# Le premier compte devient administrateur. Mettez VOTRE e-mail et VOTRE mot de passe :
# aucun écran ne permet de le changer ensuite
curl -fsS -X POST http://127.0.0.1:3000/api/auth/sign-up/email \\
  -H 'content-type: application/json' \\
  -d '{"name":"Admin","email":"VOTRE_EMAIL","password":"VOTRE_MOT_DE_PASSE_ADMIN"}'

# L’interface d’administration, sur http://127.0.0.1:3001
pnpm dev:admin`

const status = ref('')
async function copy() {
  try {
    await navigator.clipboard.writeText(quickstart)
    status.value = 'Commandes copiées.'
  }
  catch {
    status.value = 'La copie a échoué. Sélectionnez le texte à la main.'
  }
}
</script>

<template>
  <section id="heberger" class="site-wrap site-split scroll-mt-lg" aria-labelledby="heberger-title">
    <div class="flex flex-col items-start gap-lg">
      <header class="site-head !mb-0">
        <h2 id="heberger-title" class="site-h2">
          Héberger votre instance
        </h2>
        <p class="site-lead text-system-on-surface-variant">
          Une base Postgres, une API et une interface d’administration.
          Les images sont publiées sur GHCR&nbsp;; le code est sous licence AGPL-3.0.
        </p>
      </header>
      <ol class="grid gap-md">
        <li v-for="(step, index) in steps" :key="step.title" class="grid grid-cols-[2rem_1fr]">
          <span class="site-h3 num text-system-primary" aria-hidden="true">{{ index + 1 }}</span>
          <div>
            <strong class="block text-title-md">{{ step.title }}</strong>
            <span class="text-system-on-surface-variant">{{ step.body }}</span>
          </div>
        </li>
      </ol>
      <Button variant="tonal" class="site-btn-lg" :href="deploymentDocUrl">
        Lire le guide d’installation
      </Button>
      <p class="text-body-md text-system-on-surface-variant">
        Avant le premier lancement, copiez <code class="font-mono">.env.example</code> vers <code class="font-mono">.env</code>, changez
        <code class="font-mono">POSTGRES_PASSWORD</code>, <code class="font-mono">BETTER_AUTH_SECRET</code> et
        <code class="font-mono">NUMBER_HASH_SECRET</code>, et adaptez
        <code class="font-mono">DATABASE_URL</code>&nbsp;: les valeurs par défaut sont publiques, et le mot de passe de la base
        ne change plus une fois celle-ci créée. Choisissez aussi l’e-mail et le mot de passe du premier compte dans la commande.
      </p>
      <p class="text-body-md text-system-on-surface-variant">
        À savoir&nbsp;: les sauvegardes de la base contiennent des numéros en clair. Traitez-les comme des données sensibles.
      </p>
    </div>

    <figure class="min-w-0 overflow-hidden border border-system-outline-variant rounded-3xl bg-system-surface-container-high">
      <figcaption class="min-h-14 flex flex-wrap items-center justify-between gap-x-md gap-y-xs border-b border-system-outline-variant py-sm pl-lg pr-sm text-label-lg">
        <span>Démarrage rapide</span>
        <span class="flex flex-wrap items-center gap-sm">
          <span role="status">{{ status }}</span>
          <Button variant="text" @click="copy">
            <NmccIcon name="copy" :size="18" />
            Copier
          </Button>
        </span>
      </figcaption>
      <pre class="m-0 overflow-x-auto p-lg text-[length:0.875rem] leading-[1.7] font-mono focus-visible:!-outline-offset-4" tabindex="0" role="region" aria-label="Commandes de démarrage rapide"><code>{{ quickstart }}</code></pre>
    </figure>
  </section>
</template>
