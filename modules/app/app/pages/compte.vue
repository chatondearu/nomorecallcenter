<script setup lang="ts">
import { accountFailure } from '../utils/account-errors'
import { repoUrl } from '../utils/links'

useHead({
  title: 'Mon compte et mes données · nomorecallcenter',
  meta: [{ name: 'robots', content: 'noindex' }],
})

// The cookie of the request is forwarded during server rendering.
const requestFetch = useRequestFetch()
const { data: account, error: readError, refresh } = await useAsyncData('account', () =>
  requestFetch('/api/account'))

const deleted = ref(false)
const view = computed(() => {
  if (deleted.value)
    return 'deleted'
  if (readError.value?.statusCode === 401)
    return 'sign-in'
  return account.value ? 'account' : 'unreachable'
})

const email = ref('')
const password = ref('')
const busy = ref(false)
const failure = ref('')

// The page is server-rendered: a submit before hydration would reload it with the fields.
const hydrated = ref(false)
onMounted(() => {
  hydrated.value = true
})

// The content is replaced: move focus to the new state's title.
watch(view, async () => {
  failure.value = ''
  await nextTick()
  window.scrollTo(0, 0)
  document.querySelector<HTMLElement>('main h1')?.focus()
})

/** One action at a time; the typed password never outlives it. */
async function run(action: () => Promise<unknown>, explain = accountFailure) {
  if (busy.value)
    return
  busy.value = true
  failure.value = ''
  try {
    await action()
  }
  catch (error) {
    failure.value = explain(error)
  }
  finally {
    password.value = ''
    busy.value = false
  }
}

function signIn() {
  return run(async () => {
    await $fetch('/api/auth/sign-in/email', { method: 'POST', body: { email: email.value, password: password.value } })
    await refresh()
  }, (error) => {
    const { status } = (error ?? {}) as { status?: number }
    return status === 400 || status === 401 || status === 403
      ? 'Adresse e-mail ou mot de passe incorrect.'
      : accountFailure(error)
  })
}

function signOut() {
  return run(async () => {
    await $fetch('/api/auth/sign-out', { method: 'POST', body: {} })
    await refresh()
  })
}

function remove() {
  return run(async () => {
    if (account.value?.deletionMode === 'immediate') {
      await $fetch('/api/auth/delete-user', { method: 'POST', body: { password: password.value } })
      deleted.value = true
      return
    }
    await $fetch('/api/account/deletion-request', { method: 'POST', body: { password: password.value } })
    await refresh()
  })
}

const date = new Intl.DateTimeFormat('fr-FR', { dateStyle: 'long', timeZone: 'Europe/Paris' })
const formatDate = (value: string) => date.format(new Date(value))

const card = 'flex flex-col gap-md rounded-card border border-system-outline-variant p-md'
</script>

<template>
  <div class="site min-h-dvh flex flex-col bg-system-background text-system-on-background">
    <header class="mx-auto max-w-xl w-full flex flex-wrap items-center justify-between gap-sm px-md py-md">
      <a href="/" class="flex" translate="no">
        <BrandLogo />
      </a>
    </header>

    <main class="mx-auto max-w-xl w-full flex-1 flex flex-col gap-lg px-md py-lg">
      <h1 tabindex="-1" class="text-headline-md">
        {{ view === 'deleted' ? 'Compte supprimé' : 'Mon compte et mes données' }}
      </h1>

      <template v-if="view === 'sign-in'">
        <p class="text-system-on-surface-variant">
          Connectez-vous pour télécharger vos données ou supprimer votre compte.
        </p>
        <form method="post" class="flex flex-col gap-md" @submit.prevent="signIn">
          <Field v-model="email" label="Adresse e-mail" type="email" name="email" autocomplete="email" :spellcheck="false" required />
          <Field v-model="password" label="Mot de passe" type="password" name="password" autocomplete="current-password" required />
          <Banner v-if="failure" tone="error">
            {{ failure }}
          </Banner>
          <Button type="submit" :busy="busy" :disabled="!hydrated">
            Se connecter
          </Button>
        </form>
      </template>

      <Banner v-else-if="view === 'unreachable'" tone="error">
        Impossible de lire votre compte. Vérifiez votre connexion, puis réessayez.
        <template #action>
          <Button variant="text" size="sm" @click="refresh()">
            Réessayer
          </Button>
        </template>
      </Banner>

      <template v-else-if="view === 'deleted'">
        <p>Votre compte et ses données ont été supprimés de cette instance. L’application se déconnectera à son prochain échange avec elle.</p>
        <DeletionScope lang="fr" />
      </template>

      <template v-else-if="account">
        <div class="flex flex-wrap items-center justify-between gap-sm">
          <p class="break-anywhere">
            Connecté avec <span class="font-mono">{{ account.email }}</span>
          </p>
          <Button variant="text" size="sm" :disabled="!hydrated" @click="signOut">
            Se déconnecter
          </Button>
        </div>

        <section :class="card" aria-labelledby="export-title">
          <h2 id="export-title" class="text-title-md">
            Télécharger mes données
          </h2>
          <p>
            Un fichier JSON avec votre profil, vos règles, vos propositions et votre historique d’appels
            (début du numéro, heure et résultat, jamais le numéro complet).
          </p>
          <p class="text-system-on-surface-variant">
            Pour une demande d’accès complète au titre du RGPD, adressez-vous à la personne qui exploite cette instance.
          </p>
          <div>
            <Button variant="tonal" href="/api/account/export" download>
              Télécharger mes données
            </Button>
          </div>
        </section>

        <section :class="card" aria-labelledby="delete-title">
          <h2 id="delete-title" class="text-title-md">
            Supprimer mon compte
          </h2>

          <template v-if="account.role === 'admin'">
            <p>
              Vous administrez cette instance&nbsp;: ce compte ne peut pas être supprimé, l’instance n’aurait plus d’administrateur.
            </p>
            <p>
              Pour tout effacer, supprimez l’instance&nbsp;: <code>docker compose down -v</code> détruit sa base
              (<a class="site-link" :href="`${repoUrl}/blob/main/doc/deployment.md#erasing-an-instance`">documentation</a>).
              Si vous ne gérez pas le serveur, demandez à la personne qui le gère.
            </p>
          </template>

          <template v-else-if="account.deletionRequestedAt && account.deletionDeadline">
            <Banner tone="watch">
              Suppression demandée le {{ formatDate(account.deletionRequestedAt) }}.
              Elle doit être traitée au plus tard le {{ formatDate(account.deletionDeadline) }}.
            </Banner>
            <p>
              En attendant, votre compte fonctionne et continue d’enregistrer les appels.
              Pour arrêter, déconnectez-vous dans l’application (Paramètres).
            </p>
            <DeletionScope lang="fr" />
          </template>

          <template v-else>
            <p v-if="account.deletionMode === 'immediate'">
              Le compte est supprimé dès la confirmation. C’est définitif.
            </p>
            <p v-else>
              L’administrateur de cette instance traite la demande sous un mois.
              D’ici là, votre compte fonctionne et continue d’enregistrer les appels.
            </p>
            <DeletionScope lang="fr" />
            <form method="post" class="flex flex-col gap-md" @submit.prevent="remove">
              <Field v-model="password" label="Mot de passe, pour confirmer" type="password" name="password" autocomplete="current-password" required />
              <div>
                <Button type="submit" variant="danger" :busy="busy" :disabled="!hydrated">
                  {{ account.deletionMode === 'immediate' ? 'Supprimer définitivement mon compte' : 'Demander la suppression de mon compte' }}
                </Button>
              </div>
            </form>
          </template>
        </section>

        <Banner v-if="failure" tone="error">
          {{ failure }}
        </Banner>
      </template>
    </main>

    <footer class="mx-auto max-w-xl w-full px-md pb-lg">
      <nav class="flex flex-wrap gap-md text-body-md" aria-label="Pied de page">
        <a href="/account-deletion" class="site-link">Suppression de compte</a>
        <a href="/privacy" class="site-link">Confidentialité</a>
        <a href="/terms" class="site-link">Conditions d’utilisation</a>
      </nav>
    </footer>
  </div>
</template>
