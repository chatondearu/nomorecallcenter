<script setup lang="ts">
definePageMeta({
  middleware: 'admin',
})
useHead({ title: 'Listes' })

interface BlockList {
  slug: string
  name: string
  licence: string
  attribution: string
  sourceDate: string
  enabled: boolean
  entryCount: number
}

const { apiFetch, errorMessage } = useApi()
const toast = useToast()

const dialogOpen = ref(false)
const candidate = ref<BlockList | null>(null)
const busy = ref<string | null>(null)
const actionFailure = ref('')

const { data, failure, load } = usePolledApi<{ memberCount: number, lists: BlockList[] }>(
  '/api/admin/lists',
  () => dialogOpen.value,
)

const members = computed(() => {
  const n = data.value?.memberCount ?? 0
  return n > 1 ? `des ${n} membres` : 'du membre'
})

function entries(n: number) {
  return `${n} ${n > 1 ? 'motifs' : 'motif'}`
}

/** Switching off removes a protection, so it is confirmed; switching on is immediate. */
function toggle(list: BlockList) {
  if (busy.value)
    return
  if (!list.enabled) {
    void apply(list, true)
    return
  }
  candidate.value = list
  dialogOpen.value = true
}

async function apply(list: BlockList, enabled: boolean) {
  if (busy.value)
    return
  busy.value = list.slug
  actionFailure.value = ''
  try {
    await apiFetch(`/api/admin/lists/${list.slug}`, { method: 'PATCH', body: { enabled } })
    toast.show({ text: `${list.name} ${enabled ? 'activée' : 'désactivée'}` })
  }
  catch (e: unknown) {
    actionFailure.value = errorMessage(e)
  }
  finally {
    // Closed first: the reload below is ignored while the dialog is open.
    dialogOpen.value = false
    await load()
    busy.value = null
  }
}
</script>

<template>
  <div class="flex flex-col gap-lg max-w-5xl">
    <PageHeader
      title="Listes"
      description="Listes de blocage de l’instance. Une liste désactivée n’est plus bloquée sur le téléphone des membres après leur prochaine synchronisation. L’application 0.3.0 ignore les listes et continue de bloquer son préfixe 0892 intégré."
    />

    <Banner v-if="actionFailure" tone="error">
      {{ actionFailure }}
    </Banner>
    <Banner v-if="failure" :tone="data ? 'watch' : 'error'">
      {{ data ? `Données non actualisées. ${failure}` : failure }}
      <template #action>
        <Button variant="text" size="sm" @click="load">
          Réessayer
        </Button>
      </template>
    </Banner>

    <p v-if="!data && !failure" class="text-system-on-surface-variant">
      Chargement…
    </p>

    <ul v-if="data" class="flex flex-col gap-md">
      <li
        v-for="list in data.lists"
        :key="list.slug"
        class="flex flex-col gap-sm rounded-card border border-system-outline-variant bg-system-surface p-md"
      >
        <div class="flex flex-wrap items-center justify-between gap-md">
          <h2 class="text-title-md">
            {{ list.name }}
          </h2>
          <div class="flex items-center gap-md">
            <StatusPill :tone="list.enabled ? 'info' : 'neutral'">
              {{ list.enabled ? 'Activée' : 'Désactivée' }}
            </StatusPill>
            <Button
              :variant="list.enabled ? 'outlined' : 'tonal'"
              :busy="busy === list.slug"
              :disabled="busy !== null && busy !== list.slug"
              @click="toggle(list)"
            >
              {{ list.enabled ? 'Désactiver' : 'Activer' }}<span class="sr-only"> la liste {{ list.name }}</span>
            </Button>
          </div>
        </div>
        <dl class="grid gap-x-md gap-y-xs md:grid-cols-[max-content_1fr]">
          <dt class="text-system-on-surface-variant">
            Motifs
          </dt>
          <dd class="num">
            {{ entries(list.entryCount) }}
          </dd>
          <dt class="text-system-on-surface-variant">
            Licence
          </dt>
          <dd>{{ list.licence }}</dd>
          <dt class="text-system-on-surface-variant">
            Attribution
          </dt>
          <dd class="break-words" lang="en">
            {{ list.attribution }}
          </dd>
          <dt class="text-system-on-surface-variant">
            Date de la source
          </dt>
          <dd class="num">
            {{ formatDay(list.sourceDate) }}
          </dd>
        </dl>
      </li>
    </ul>

    <Dialog
      v-model:open="dialogOpen"
      :title="`Désactiver la liste ${candidate?.name ?? ''} ?`"
      confirm-label="Désactiver la liste"
      danger
      :busy="busy !== null"
      @confirm="candidate && apply(candidate, false)"
    >
      <p>Ses {{ entries(candidate?.entryCount ?? 0) }} ne seront plus bloqués sur le téléphone {{ members }}, dès leur prochaine synchronisation.</p>
      <p class="mt-md">
        Les règles personnelles des membres ne changent pas. Vous pourrez réactiver la liste.
      </p>
    </Dialog>
  </div>
</template>
