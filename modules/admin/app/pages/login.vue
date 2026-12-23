<script setup lang="ts">
definePageMeta({
  layout: 'auth',
  middleware: 'admin',
})

useHead({ title: 'Connexion' })

const route = useRoute()
const { signIn, refresh, user } = useAdminSession()
const { errorMessage } = useApi()

const adminRequired = 'Un compte administrateur est requis.'

const email = ref('')
const password = ref('')
const showPassword = ref(false)
const pending = ref(false)
/** `form` is a failure no single field explains. */
const failure = ref<{ on: 'email' | 'password' | 'form', message: string, credentials?: boolean } | null>(null)
const form = ref<HTMLFormElement | null>(null)
const banner = ref<HTMLElement | null>(null)

// The page is server-rendered: a submit before hydration would reload it with the fields.
const hydrated = ref(false)

watch(failure, async (value) => {
  if (!value)
    return
  await nextTick()
  if (value.on === 'form')
    banner.value?.focus()
  else
    form.value?.querySelector<HTMLInputElement>(`input[name="${value.on}"]`)?.focus()
})

onMounted(async () => {
  hydrated.value = true
  if (route.query.error === 'admin')
    failure.value = { on: 'form', message: adminRequired }
  await refresh()
  if (user.value?.role === 'admin') {
    await navigateTo((route.query.redirect as string) || '/')
  }
})

async function onSubmit() {
  if (pending.value)
    return
  failure.value = null
  if (!email.value.trim()) {
    failure.value = { on: 'email', message: 'Saisissez votre adresse e-mail.' }
    return
  }
  if (!password.value) {
    failure.value = { on: 'password', message: 'Saisissez votre mot de passe.' }
    return
  }
  pending.value = true
  try {
    const sessionUser = await signIn(email.value.trim(), password.value)
    if (!sessionUser || sessionUser.role !== 'admin') {
      failure.value = { on: 'form', message: adminRequired }
      return
    }
    await navigateTo((route.query.redirect as string) || '/')
  }
  catch (e: unknown) {
    const message = errorMessage(e)
    // Here a 401 means wrong credentials, not an expired session, and a 403 a refused
    // request (origin check), not a missing role.
    const status = (e as { statusCode?: number }).statusCode
    if (status === 401)
      failure.value = { on: 'password', message: 'Adresse e-mail ou mot de passe incorrect. Vérifiez-les, puis réessayez.', credentials: true }
    else if (status === 403)
      failure.value = { on: 'form', message: 'Connexion refusée par le serveur. Vérifiez l’adresse de l’administration, puis réessayez.' }
    else
      failure.value = { on: 'form', message }
  }
  finally {
    pending.value = false
  }
}
</script>

<template>
  <form
    ref="form"
    method="post"
    novalidate
    class="flex flex-col gap-md"
    :aria-busy="pending || undefined"
    @submit.prevent="onSubmit"
  >
    <div class="flex flex-col items-start gap-sm">
      <BrandLogo :height="32" />
      <h1 class="text-headline-sm">
        Connexion administrateur
      </h1>
    </div>

    <Field
      v-model="email"
      label="Adresse e-mail"
      type="email"
      name="email"
      autocomplete="username"
      :spellcheck="false"
      :readonly="pending"
      :error="failure?.on === 'email' ? failure.message : undefined"
      :invalid-by="failure?.credentials ? 'login-error' : undefined"
    />

    <Field
      v-model="password"
      label="Mot de passe"
      :type="showPassword ? 'text' : 'password'"
      name="password"
      autocomplete="current-password"
      :spellcheck="false"
      :readonly="pending"
      :error="failure?.on === 'password' ? failure.message : undefined"
      message-id="login-error"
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

    <div v-if="failure?.on === 'form'" ref="banner" tabindex="-1">
      <Banner tone="error">
        {{ failure.message }}
      </Banner>
    </div>

    <Button type="submit" class="w-full" :busy="pending" :disabled="!hydrated">
      {{ pending ? 'Connexion…' : 'Se connecter' }}
    </Button>

    <p class="text-body-sm text-system-on-surface-variant">
      Réservé aux administrateurs. Les membres se connectent depuis l’application.
    </p>
  </form>
</template>
