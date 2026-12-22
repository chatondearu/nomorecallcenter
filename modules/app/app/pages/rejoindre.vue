<script setup lang="ts">
import { signupFailure } from '../utils/signup-errors'

const releasesUrl = 'https://github.com/chatondearu/nomorecallcenter/releases'
const repoUrl = 'https://github.com/chatondearu/nomorecallcenter'

useHead({
  title: 'Rejoindre une instance · nomorecallcenter',
  meta: [
    { name: 'robots', content: 'noindex' },
    // The token is in the address. Also sent as a header (nuxt.config.ts).
    { name: 'referrer', content: 'no-referrer' },
  ],
})

const route = useRoute()
// Tokens are base64url. Anything else (`..` would change the path read below) is no invitation.
const query = route.query.invitation
const token = typeof query === 'string' && /^[\w-]+$/.test(query) ? query : ''

// The public address of the instance: BETTER_AUTH_URL, read on the server at run time.
const requestOrigin = useRequestURL().origin
const instanceUrl = useState('instance-url', () =>
  ((import.meta.server && process.env.BETTER_AUTH_URL) || requestOrigin).replace(/\/$/, ''))
const instanceHost = computed(() => new URL(instanceUrl.value).host)

const { data: invite, error: readError, refresh } = await useAsyncData('invite', () =>
  token
    ? $fetch(`/api/invites/by-token/${encodeURIComponent(token)}`)
    : Promise.resolve(null))

const refused = ref(false)
const created = ref(false)
const view = computed(() => {
  if (created.value)
    return 'created'
  if (refused.value || !token || readError.value?.statusCode === 404)
    return 'invalid'
  // A failed read says nothing about the invitation.
  return invite.value ? 'form' : 'unreachable'
})

const expiry = computed(() => invite.value
  ? new Intl.DateTimeFormat('fr-FR', { dateStyle: 'long', timeZone: 'Europe/Paris' })
      .format(new Date(invite.value.expiresAt))
  : '')

const name = ref('')
const email = ref('')
// A retried read fills the bound address too.
watch(() => invite.value?.email, (bound) => {
  if (bound)
    email.value = bound
}, { immediate: true })
const password = ref('')
const showPassword = ref(false)
const busy = ref(false)
const failure = ref('')

// The page is server-rendered: a submit before hydration would reload it with the fields.
const hydrated = ref(false)
onMounted(() => {
  hydrated.value = true
})

// The submit button is gone with the form: move focus to the new state's title.
watch(view, async () => {
  await nextTick()
  window.scrollTo(0, 0)
  document.querySelector<HTMLElement>('main h1')?.focus()
})

async function createAccount() {
  if (busy.value)
    return
  busy.value = true
  failure.value = ''
  try {
    await $fetch('/api/auth/sign-up/email', {
      method: 'POST',
      body: { name: name.value, email: email.value, password: password.value, inviteToken: token },
    })
    password.value = ''
    created.value = true
  }
  catch (error) {
    const result = signupFailure(error)
    if (result.invalidInvite)
      refused.value = true
    else
      failure.value = result.message
  }
  finally {
    busy.value = false
  }
}

const badge = 'flex h-10 w-10 items-center justify-center rounded-full'
const link = 'text-system-primary underline underline-offset-2'
</script>

<template>
  <div class="site min-h-dvh flex flex-col bg-system-background text-system-on-background">
    <a
      href="#contenu"
      class="sr-only focus:not-sr-only focus:absolute focus:z-50 focus:bg-system-surface focus:p-sm focus:text-system-primary"
    >
      Aller au contenu
    </a>
    <header class="mx-auto max-w-xl w-full flex flex-wrap items-center justify-between gap-sm px-md py-md">
      <a href="/" class="flex" translate="no">
        <BrandLogo />
      </a>
      <span class="break-anywhere font-mono text-body-md text-system-on-surface-variant">{{ instanceHost }}</span>
    </header>

    <main id="contenu" class="mx-auto max-w-xl w-full flex-1 px-md py-lg">
      <section v-if="view === 'form'" class="flex flex-col gap-lg">
        <header class="flex flex-col gap-sm">
          <h1 class="text-headline-md">
            Rejoindre cette instance
          </h1>
          <p class="text-system-on-surface-variant">
            Vous êtes invité sur <span class="break-anywhere font-mono">{{ instanceHost }}</span>, une instance
            <span translate="no">nomorecallcenter</span>. Créez votre compte ici, puis connectez l’application Android.
          </p>
          <p class="text-body-md text-system-on-surface-variant">
            Invitation valable jusqu’au {{ expiry }}.
          </p>
        </header>

        <form method="post" class="flex flex-col gap-md" @submit.prevent="createAccount">
          <!-- Account fields: one block, moved to a shared component by #86 (PRD-85). -->
          <Field v-model="name" label="Nom" name="name" autocomplete="name" required />
          <Field
            v-model="email"
            label="Adresse e-mail"
            type="email"
            name="email"
            autocomplete="email"
            :spellcheck="false"
            :readonly="!!invite?.email"
            :supporting-text="invite?.email ? 'L’invitation est liée à cette adresse : elle ne peut pas être modifiée.' : undefined"
            required
          />
          <Field
            v-model="password"
            label="Mot de passe"
            :type="showPassword ? 'text' : 'password'"
            name="password"
            autocomplete="new-password"
            :spellcheck="false"
            supporting-text="8 caractères au minimum."
            :minlength="8"
            required
          >
            <template #trailing>
              <button
                type="button"
                class="min-h-control min-w-target flex cursor-pointer items-center justify-center border-0 rounded-control bg-transparent text-system-on-surface-variant state-layer max-md:min-h-target"
                aria-label="Afficher le mot de passe"
                :aria-pressed="showPassword"
                @click="showPassword = !showPassword"
              >
                <NmccIcon name="eye" :size="20" />
              </button>
            </template>
          </Field>

          <Banner v-if="failure" tone="error">
            {{ failure }}
          </Banner>
          <Button type="submit" :busy="busy" :disabled="!hydrated">
            Créer mon compte
          </Button>
        </form>

        <p class="text-body-md text-system-on-surface-variant">
          Avant de créer un compte :
          <a href="/#vie-privee" :class="link">ce que cette instance enregistre</a>.
        </p>
      </section>

      <section v-else-if="view === 'invalid'" class="flex flex-col gap-md">
        <span :class="badge" class="bg-system-error-container text-system-on-error-container">
          <NmccIcon name="error" />
        </span>
        <h1 tabindex="-1" class="text-headline-md">
          Cette invitation n’est plus valable
        </h1>
        <p class="text-system-on-surface-variant">
          Le lien a expiré, a déjà servi à créer un compte, ou il est incomplet. Aucun compte n’a été créé.
        </p>
        <p class="text-system-on-surface-variant">
          Demandez un nouveau lien à la personne qui administre
          <span class="break-anywhere font-mono">{{ instanceHost }}</span>.
          Si vous avez déjà un compte, connectez-vous depuis l’application.
        </p>
        <div>
          <Button variant="tonal" href="/">
            Découvrir nomorecallcenter
          </Button>
        </div>
      </section>

      <section v-else-if="view === 'unreachable'" class="flex flex-col gap-md">
        <h1 class="text-headline-md">
          Impossible de lire l’invitation
        </h1>
        <Banner tone="error">
          L’instance est injoignable. Vérifiez votre connexion, puis réessayez.
          <template #action>
            <Button variant="text" size="sm" @click="refresh()">
              Réessayer
            </Button>
          </template>
        </Banner>
      </section>

      <section v-else class="flex flex-col gap-lg">
        <header class="flex flex-col gap-sm">
          <span :class="badge" class="bg-system-status-allowed-container text-system-on-status-allowed-container">
            <NmccIcon name="check" />
          </span>
          <h1 tabindex="-1" class="text-headline-md">
            Compte créé
          </h1>
          <p class="text-system-on-surface-variant">
            Vous êtes membre de <span class="break-anywhere font-mono">{{ instanceHost }}</span>.
            Il reste trois étapes, sur votre téléphone Android.
          </p>
        </header>

        <ol class="m-0 flex list-decimal flex-col gap-lg pl-md">
          <li>
            <div class="flex flex-col items-start gap-sm">
              <h2 class="text-title-md">
                Installez l’application
              </h2>
              <p class="text-system-on-surface-variant">
                Pour Android 10 ou plus récent. Android vous demandera d’autoriser l’installation.
              </p>
              <Button :href="releasesUrl">
                Télécharger depuis GitHub
              </Button>
            </div>
          </li>
          <li>
            <div class="flex flex-col gap-sm">
              <h2 class="text-title-md">
                Connectez l’instance
              </h2>
              <p class="text-system-on-surface-variant">
                Dans l’application, ouvrez Paramètres puis « Connecter une instance ». Collez cette adresse,
                puis connectez-vous avec <span class="break-anywhere font-mono">{{ email }}</span> et votre mot de passe.
              </p>
              <CopyField
                label="Adresse de l’instance"
                :value="instanceUrl"
                action-label="Copier l’adresse"
                copied-text="Adresse copiée."
                failed-text="La copie a échoué. Sélectionnez l’adresse à la main."
              />
            </div>
          </li>
          <li>
            <div class="flex flex-col gap-sm">
              <h2 class="text-title-md">
                Activez le filtrage d’appels
              </h2>
              <p class="text-system-on-surface-variant">
                Android vous demande de confier ce rôle à l’application. Une fois accordé, l’accueil indique
                « Protection active ».
              </p>
            </div>
          </li>
        </ol>
      </section>
    </main>

    <footer class="mx-auto max-w-xl w-full px-md pb-lg">
      <nav class="flex flex-wrap gap-md text-body-md" aria-label="Pied de page">
        <a :href="repoUrl" :class="link" rel="noreferrer">Code source</a>
        <a :href="`${repoUrl}/blob/main/LICENSE`" :class="link" rel="noreferrer">Licence AGPL-3.0</a>
        <a href="/#vie-privee" :class="link">Confidentialité</a>
      </nav>
    </footer>
  </div>
</template>
