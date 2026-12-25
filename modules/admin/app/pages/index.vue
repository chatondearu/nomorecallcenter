<script setup lang="ts">
definePageMeta({
  middleware: 'admin',
})

useHead({ title: 'Vue d’ensemble' })

type Counters = Record<'screened' | 'blocked' | 'allowed', number>

interface InstanceStats {
  proposalFunnel?: {
    pending: number
    approved: number
    rejected: number
  }
  eventVolume?: number
  pendingDeletions?: number
  counters: { '7d': Counters, '30d': Counters }
}

const { apiFetch, errorMessage } = useApi()
// The last successful data: a failed poll never replaces it (ADM-10).
const stats = ref<InstanceStats | null>(null)
const updatedAt = ref('')
const failure = ref('')
const announcement = ref('')
const announcer = createAnnouncer(announcement)
let signature = ''

const funnel = computed(() => stats.value?.proposalFunnel ?? { pending: 0, approved: 0, rejected: 0 })

const queueTitle = computed(() => {
  const n = funnel.value.pending
  if (!n)
    return 'Aucune proposition en attente'
  return n === 1 ? '1 proposition en attente' : `${n} propositions en attente`
})

const deletionsTitle = computed(() => {
  const n = stats.value?.pendingDeletions ?? 0
  return n === 1 ? '1 demande de suppression de compte' : `${n} demandes de suppression de compte`
})

const isFresh = computed(() => {
  if (!stats.value)
    return false
  const { pending, approved, rejected } = funnel.value
  const calls = Object.values(stats.value.counters).flatMap(window => Object.values(window))
  return [pending, approved, rejected, stats.value.eventVolume ?? 0, ...calls].every(n => !n)
})

const columns = [
  { key: 'label', label: 'Issue', rowHeading: true },
  { key: 'week', label: '7 j', align: 'end' as const },
  { key: 'month', label: '30 j', align: 'end' as const },
]

const rows = computed(() => {
  const counters = stats.value?.counters
  if (!counters)
    return []
  const format = new Intl.NumberFormat('fr-FR')
  return ([
    { key: 'screened', label: 'Analysés', tone: 'neutral' },
    { key: 'blocked', label: 'Bloqués', tone: 'blocked' },
    { key: 'allowed', label: 'Autorisés', tone: 'allowed' },
  ] as const).map(row => ({
    ...row,
    week: format.format(counters['7d'][row.key]),
    month: format.format(counters['30d'][row.key]),
  }))
})

async function load() {
  try {
    const next = await apiFetch<InstanceStats>('/api/stats/instance')
    stats.value = next
    failure.value = ''
    // Emptied when nothing changed, so a later failure is announced again.
    announcer.set('')
    updatedAt.value = new Date().toLocaleTimeString('fr-FR')
    // `retentionCutoff` moves at every call: compare what is shown only.
    const shown = JSON.stringify([next.proposalFunnel, next.counters, next.pendingDeletions])
    if (signature && shown !== signature)
      announcer.repeat('Compteurs mis à jour.')
    signature = shown
  }
  catch (e: unknown) {
    failure.value = errorMessage(e)
    // Retrying cannot help an expired session; the login page clears the stale user.
    if ((e as { statusCode?: number }).statusCode === 401) {
      await navigateTo({ path: '/login', query: { redirect: '/' } })
      return
    }
    // The banner appears with its text already in it, which is not reliably read.
    if (stats.value)
      announcer.set(`Données non actualisées. ${failure.value}`)
  }
}

// Loaded in the browser only, so the update time is the reader's local time.
let timer: ReturnType<typeof setInterval> | undefined
onMounted(() => {
  void load()
  timer = setInterval(() => {
    void load()
  }, 5000)
})
onUnmounted(() => {
  if (timer)
    clearInterval(timer)
})
</script>

<template>
  <div class="flex flex-col gap-lg max-w-5xl">
    <PageHeader title="Vue d’ensemble" description="Ce qui attend une décision, puis l’activité de l’instance.">
      <template #action>
        <p v-if="updatedAt && !failure" class="text-system-on-surface-variant num">
          Mis à jour à {{ updatedAt }} · actualisation automatique
        </p>
      </template>
    </PageHeader>

    <p class="sr-only" aria-live="polite">
      {{ announcement }}
    </p>

    <Banner v-if="failure" :tone="stats ? 'watch' : 'error'">
      <template v-if="stats">
        Données non actualisées. {{ failure }} Dernière mise à jour à {{ updatedAt }}.
      </template>
      <template v-else>
        {{ failure }}
      </template>
      <template #action>
        <Button variant="text" size="sm" @click="load">
          Réessayer
        </Button>
      </template>
    </Banner>

    <!-- Outside the branches below: a request waits even on an instance without calls. -->
    <section
      v-if="stats?.pendingDeletions"
      class="flex flex-wrap items-center justify-between gap-md rounded-card border border-system-outline-variant bg-system-surface-container p-md"
      aria-labelledby="deletions-title"
    >
      <h2 id="deletions-title" class="text-title-lg num">
        {{ deletionsTitle }}
      </h2>
      <Button to="/deletions" variant="tonal">
        Traiter les demandes
      </Button>
    </section>

    <p v-if="!stats && !failure" class="text-system-on-surface-variant">
      Chargement…
    </p>

    <EmptyState v-else-if="isFresh" title="Aucun appel analysé pour l’instant">
      <template #illustration>
        <NmccIllustration name="repos" />
      </template>
      Les compteurs sur 7 et 30 jours apparaîtront après le premier appel filtré par un membre.
      <template #action>
        <Button to="/invites">
          Inviter un membre
        </Button>
      </template>
    </EmptyState>

    <template v-else-if="stats">
      <section
        class="flex flex-wrap items-center justify-between gap-md rounded-card border border-system-outline-variant bg-system-surface-container p-md"
        aria-labelledby="queue-title"
      >
        <div class="flex flex-col gap-xs">
          <h2 id="queue-title" class="text-title-lg num">
            {{ queueTitle }}
          </h2>
          <p class="text-system-on-surface-variant">
            Depuis la création de l’instance : {{ funnel.approved }} approuvées, {{ funnel.rejected }} rejetées.
          </p>
        </div>
        <Button v-if="funnel.pending" to="/proposals">
          Examiner les propositions
        </Button>
      </section>

      <section class="flex flex-col gap-sm" aria-labelledby="calls-title">
        <h2 id="calls-title" class="text-title-md">
          Appels
        </h2>
        <DataTable class="max-w-128" caption="Appels analysés, bloqués et autorisés sur les 7 et les 30 derniers jours" :columns="columns" :rows="rows" row-key="key">
          <template #cell-label="{ row }">
            <StatusPill :tone="row.tone">
              {{ row.label }}
            </StatusPill>
          </template>
        </DataTable>
        <p class="text-system-on-surface-variant">
          Tous membres confondus. Détail appel par appel :
          <NuxtLink to="/events" class="text-system-primary underline underline-offset-2">Événements</NuxtLink>.
        </p>
      </section>
    </template>
  </div>
</template>
