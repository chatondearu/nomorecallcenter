<script setup lang="ts">
import type { SetupFailure } from '../utils/setup-errors'
import { PASSWORD_TOO_SHORT, setupFailure } from '../utils/setup-errors'

definePageMeta({
  layout: 'auth',
  middleware: 'admin',
})

useHead({
  title: 'Créer le compte administrateur',
  meta: [{ name: 'robots', content: 'noindex' }],
})

const { signUp, readNeedsSetup } = useAdminSession()
const { errorMessage } = useApi()

const name = ref('')
const email = ref('')
const password = ref('')
const pending = ref(false)
const view = ref<'form' | 'done' | 'already'>('form')
const errors = ref<{ name?: string, email?: string, password?: string }>({})
const banner = ref<{ kind: 'unreachable' | 'form', message: string } | null>(null)
const form = ref<HTMLFormElement | null>(null)
const bannerBox = ref<HTMLElement | null>(null)

// The page is server-rendered: a submit before hydration would reload it with the fields.
const hydrated = ref(false)
onMounted(() => {
  hydrated.value = true
})

// The submit button is gone with the form: move focus to the new state's title.
watch(view, async () => {
  await nextTick()
  document.querySelector<HTMLElement>('main h1')?.focus()
})

async function show(failure: SetupFailure) {
  if (failure.on === 'already') {
    view.value = 'already'
    return
  }
  if (failure.on === 'email' || failure.on === 'password')
    errors.value = { [failure.on]: failure.message }
  else
    banner.value = { kind: failure.on, message: failure.message }
  await nextTick()
  if (banner.value)
    bannerBox.value?.focus()
  else
    form.value?.querySelector<HTMLInputElement>(`input[name="${failure.on}"]`)?.focus()
}

async function invalid(field: 'name' | 'email' | 'password', message: string) {
  errors.value = { [field]: message }
  await nextTick()
  form.value?.querySelector<HTMLInputElement>(`input[name="${field}"]`)?.focus()
}

async function onSubmit() {
  if (pending.value)
    return
  errors.value = {}
  banner.value = null
  if (!name.value.trim())
    return invalid('name', 'Saisissez votre nom.')
  if (!email.value.trim())
    return invalid('email', 'Saisissez votre adresse e-mail.')
  if (password.value.length < 8)
    return invalid('password', PASSWORD_TOO_SHORT)

  pending.value = true
  try {
    const sessionUser = await signUp(name.value.trim(), email.value.trim(), password.value)
    password.value = ''
    // The account exists but the session could not be read back: sign in.
    if (!sessionUser) {
      await navigateTo('/login')
      return
    }
    email.value = sessionUser.email
    view.value = 'done'
  }
  catch (e: unknown) {
    errorMessage(e) // Server text to the console only.
    await show(setupFailure(e, await readNeedsSetup()))
  }
  finally {
    pending.value = false
  }
}
</script>

<template>
  <form
    v-if="view === 'form'"
    ref="form"
    method="post"
    novalidate
    class="flex flex-col gap-md"
    :aria-busy="pending || undefined"
    @submit.prevent="onSubmit"
  >
    <div class="flex flex-col items-start gap-xs">
      <BrandLogo :height="32" class="mb-sm" />
      <h1 class="text-headline-sm">
        Créer le compte administrateur
      </h1>
      <p class="text-body-md text-system-on-surface-variant">
        Le premier compte créé sur cette instance l’administre.
      </p>
    </div>

    <div v-if="banner" ref="bannerBox" tabindex="-1">
      <Banner tone="error">
        {{ banner.message }}
        <template v-if="banner.kind === 'unreachable'" #action>
          <Button type="submit" variant="text" size="sm">
            Réessayer
          </Button>
        </template>
      </Banner>
    </div>

    <AccountFields
      v-model:name="name"
      v-model:email="email"
      v-model:password="password"
      :readonly="pending"
      :errors="errors"
    />

    <Button type="submit" class="w-full" :busy="pending" :disabled="!hydrated">
      {{ pending ? 'Création…' : 'Créer le compte' }}
    </Button>
  </form>

  <div v-else-if="view === 'done'" class="flex flex-col gap-md">
    <div class="flex flex-col items-start gap-xs">
      <BrandLogo :height="32" class="mb-sm" />
      <span class="h-10 w-10 flex items-center justify-center rounded-full bg-system-status-allowed-container text-system-on-status-allowed-container">
        <NmccIcon name="check" />
      </span>
      <h1 tabindex="-1" class="text-headline-sm">
        Compte administrateur créé
      </h1>
      <p class="text-body-md text-system-on-surface-variant">
        Vous êtes connecté en tant que <span class="break-anywhere font-mono">{{ email }}</span>. Il reste deux étapes.
      </p>
    </div>
    <ol class="m-0 flex list-decimal flex-col gap-md pl-md">
      <li>
        <h2 class="text-title-md">
          Invitez des membres
        </h2>
        <p class="text-body-md text-system-on-surface-variant">
          Créez une invitation et envoyez le lien : chaque membre crée son compte sur une page de cette instance.
        </p>
      </li>
      <li>
        <h2 class="text-title-md">
          Connectez l’application
        </h2>
        <p class="text-body-md text-system-on-surface-variant">
          Dans l’application Android, ouvrez Paramètres puis « Connecter une instance ».
        </p>
      </li>
    </ol>
    <Button to="/" class="w-full">
      Ouvrir la vue d’ensemble
    </Button>
  </div>

  <div v-else class="flex flex-col gap-md">
    <div class="flex flex-col items-start gap-xs">
      <BrandLogo :height="32" class="mb-sm" />
      <h1 tabindex="-1" class="text-headline-sm">
        Cette instance est déjà configurée
      </h1>
      <p class="text-body-md text-system-on-surface-variant">
        Un compte administrateur existe déjà, créé par quelqu’un d’autre ou à l’instant. Connectez-vous pour continuer.
      </p>
    </div>
    <Button to="/login" class="w-full">
      Se connecter
    </Button>
  </div>
</template>
