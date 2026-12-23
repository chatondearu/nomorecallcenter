<script setup lang="ts">
definePageMeta({
  middleware: 'admin',
})
useHead({ title: 'Événements' })

interface FeedEvent extends Record<string, unknown> {
  id: string
  prefix: string | null
  hash: string | null
  action: 'screened' | 'blocked' | 'allowed'
  userId: string
  memberEmail: string
  occurredAt: string
  reveal: { at: string, by: string | null } | null
}

const LIMIT = 40
const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i
const STATUSES = {
  screened: { label: 'Analysé', word: 'analysé', filter: 'Analysés', tone: 'neutral', icon: null },
  blocked: { label: 'Bloqué', word: 'bloqué', filter: 'Bloqués', tone: 'blocked', icon: 'block' },
  allowed: { label: 'Autorisé', word: 'autorisé', filter: 'Autorisés', tone: 'allowed', icon: 'check' },
} as const
const statusChoices = [
  { value: '', label: 'Tous' },
  { value: 'blocked', label: STATUSES.blocked.filter },
  { value: 'allowed', label: STATUSES.allowed.filter },
  { value: 'screened', label: STATUSES.screened.filter },
] as const

const { apiFetch, errorMessage } = useApi()
const { user } = useAdminSession()
const route = useRoute()

// Filters live in the page URL; an unknown value is ignored, the API would refuse it.
const action = computed(() => {
  const value = route.query.action
  return value === 'screened' || value === 'blocked' || value === 'allowed' ? value : ''
})
const userId = computed(() => {
  const value = route.query.userId
  return typeof value === 'string' && UUID_RE.test(value) ? value : ''
})
const filtered = computed(() => !!action.value || !!userId.value)

function setFilters(next: { action?: string, userId?: string }) {
  const merged = { action: action.value, userId: userId.value, ...next }
  return navigateTo({
    query: { action: merged.action || undefined, userId: merged.userId || undefined },
  }, { replace: true })
}

const filtersEl = ref<HTMLElement | null>(null)

async function clearFilters() {
  await setFilters({ action: '', userId: '' })
  await nextTick()
  // The button that was used leaves with the filters: move to "Tous", the first chip.
  filtersEl.value?.querySelector('button')?.focus()
}

const feedPath = computed(() => {
  const query = new URLSearchParams({ limit: String(LIMIT) })
  if (action.value)
    query.set('action', action.value)
  if (userId.value)
    query.set('userId', userId.value)
  return `/api/admin/events/feed?${query}`
})

const dialogOpen = ref(false)
const candidate = ref<FeedEvent | null>(null)
const revealing = ref(false)
const actionFailure = ref('')

const { data, updatedAt, failure, load } = usePolledApi<{ events: FeedEvent[] }>(
  () => feedPath.value,
  () => dialogOpen.value,
)
const members = usePolledApi<{ members: { id: string, email: string }[] }>('/api/admin/members', () => dialogOpen.value)

// The rows on screen: a poll refreshes them in place, new events wait behind the banner.
const rows = shallowRef<FeedEvent[]>([])
const waiting = ref(0)

watch(data, (next) => {
  if (!next) {
    rows.value = []
    waiting.value = 0
    return
  }
  const merged = mergeFeed(rows.value, next.events)
  rows.value = merged.rows
  waiting.value = merged.waiting
})

// Another filter is another list: drop the rows of the previous one.
watch(feedPath, () => {
  data.value = null
  failure.value = ''
  actionFailure.value = ''
  void load()
})

const waitingLabel = computed(() => {
  const n = waiting.value
  if (!n)
    return ''
  if (n === 1)
    return '1 nouvel événement'
  return n >= LIMIT ? `${n} nouveaux événements ou plus` : `${n} nouveaux événements`
})

const tableEl = ref<HTMLElement | null>(null)

async function showWaiting() {
  rows.value = data.value?.events ?? []
  waiting.value = 0
  // The banner and its button leave: keep the focus next to the new rows.
  await nextTick()
  tableEl.value?.focus()
}

const summary = computed(() => {
  const n = rows.value.length
  const count = n >= LIMIT ? `${n} derniers événements` : `${n} ${n > 1 ? 'événements' : 'événement'}`
  const parts: string[] = []
  if (action.value)
    parts.push(STATUSES[action.value].filter.toLowerCase())
  const member = members.data.value?.members.find(m => m.id === userId.value)
  if (member)
    parts.push(member.email)
  return parts.length ? `${count} : ${parts.join(', ')}` : count
})

const columns = [
  { key: 'time', label: 'Heure', rowHeading: true },
  { key: 'member', label: 'Membre' },
  { key: 'prefix', label: 'Préfixe' },
  { key: 'status', label: 'Statut' },
  { key: 'hash', label: 'Empreinte' },
  { key: 'actions', label: 'Numéro', hideLabel: true, align: 'end' as const },
]

const prefixLabel = (prefix: string | null) => prefix ? formatPattern(prefix) : '—'

// Clear numbers stay in page memory only: gone on "Masquer" and on reload (ADR-011).
const revealed = ref<Record<string, string>>({})

function revealedNumber(id: string) {
  const number = revealed.value[id]
  return number ? formatPattern(number) : 'Aucun numéro enregistré'
}

// Read out once revealed; empties itself when that number is hidden.
const lastRevealed = ref('')
const revealAnnouncement = computed(() => revealed.value[lastRevealed.value] !== undefined
  ? `Numéro révélé et consigné : ${revealedNumber(lastRevealed.value)}`
  : '')

async function focusRow(id: string) {
  await nextTick()
  tableEl.value?.querySelector<HTMLElement>(`[data-row-action="${id}"]`)?.focus()
}

function askReveal(event: FeedEvent) {
  actionFailure.value = ''
  candidate.value = event
  dialogOpen.value = true
}

async function reveal() {
  const event = candidate.value
  if (!event || revealing.value)
    return
  revealing.value = true
  let done = false
  try {
    const body = await apiFetch<{ number: string }>(`/api/admin/events/${event.id}/reveal`, { method: 'POST' })
    revealed.value = { ...revealed.value, [event.id]: body.number }
    lastRevealed.value = event.id
    // Until the next poll, so that "Masquer" leaves the "Déjà révélé" line at once.
    const record = { at: new Date().toISOString(), by: user.value?.email ?? null }
    rows.value = rows.value.map(row => row.id === event.id ? { ...row, reveal: record } : row)
    done = true
  }
  catch (e: unknown) {
    actionFailure.value = errorMessage(e)
  }
  finally {
    dialogOpen.value = false
    revealing.value = false
    // The button that opened the dialog is gone: move to "Masquer".
    if (done)
      await focusRow(event.id)
  }
}

async function hide(id: string) {
  const { [id]: _, ...others } = revealed.value
  revealed.value = others
  await focusRow(id)
}

const copiedHash = ref('')
const manualCopy = ref('')
let copiedTimer: ReturnType<typeof setTimeout> | undefined
onUnmounted(() => clearTimeout(copiedTimer))

async function copyHash(hash: string) {
  clearTimeout(copiedTimer)
  copiedHash.value = ''
  manualCopy.value = ''
  try {
    await navigator.clipboard.writeText(hash)
    copiedHash.value = hash
    copiedTimer = setTimeout(() => (copiedHash.value = ''), 2000)
  }
  catch {
    // The clipboard is refused on a plain-HTTP instance: show the value to select.
    manualCopy.value = hash
  }
}
</script>

<template>
  <div class="flex flex-col gap-lg max-w-5xl">
    <PageHeader
      title="Événements"
      description="Appels filtrés sur les téléphones des membres. Le fil montre le préfixe et une empreinte du numéro ; un numéro en clair se révèle appel par appel, et chaque révélation est consignée."
    />

    <form ref="filtersEl" class="flex flex-wrap items-center gap-md" aria-label="Filtres" @submit.prevent>
      <div class="flex flex-wrap gap-sm" role="group" aria-label="Statut">
        <Chip
          v-for="choice in statusChoices"
          :key="choice.value"
          :selected="action === choice.value"
          @click="setFilters({ action: choice.value })"
        >
          {{ choice.label }}
        </Chip>
      </div>
      <label class="flex flex-wrap items-center gap-sm text-label-lg text-system-on-surface">
        Membre
        <select
          class="min-h-control max-w-full border border-system-outline rounded-control bg-system-surface-container-lowest px-3 text-system-on-surface max-md:min-h-target"
          name="member"
          :value="userId"
          @change="setFilters({ userId: ($event.target as HTMLSelectElement).value })"
        >
          <option value="">
            Tous les membres
          </option>
          <option v-for="member in members.data.value?.members ?? []" :key="member.id" :value="member.id">
            {{ member.email }}
          </option>
        </select>
      </label>
    </form>

    <Banner v-if="actionFailure" tone="error">
      {{ actionFailure }}
    </Banner>

    <!-- One slot of fixed minimum height: a banner that appears must not push the rows down. -->
    <div class="min-h-15 flex flex-col justify-center">
      <Banner v-if="failure" :tone="data ? 'watch' : 'error'">
        {{ data ? `Données non actualisées. ${failure}` : failure }}
        <template #action>
          <Button variant="text" size="sm" @click="load">
            Réessayer
          </Button>
        </template>
      </Banner>
      <!-- Announced by the live region below, which exists before its text changes. -->
      <Banner v-else-if="waiting" role="group">
        <span class="num">{{ waitingLabel }}</span>
        <template #action>
          <Button variant="text" size="sm" @click="showWaiting">
            Afficher
          </Button>
        </template>
      </Banner>
      <p v-else-if="data" class="flex flex-wrap items-center gap-x-md text-system-on-surface-variant num">
        <span>{{ summary }} · actualisation automatique, dernière à {{ updatedAt }}</span>
        <Button v-if="filtered" variant="text" size="sm" @click="clearFilters">
          Effacer les filtres
        </Button>
      </p>
      <p v-else class="text-system-on-surface-variant">
        Chargement…
      </p>
    </div>

    <p role="status" class="sr-only">
      {{ failure && data ? `Données non actualisées. ${failure}` : waitingLabel }}
    </p>
    <p role="status" class="sr-only">
      {{ revealAnnouncement }}
    </p>
    <p role="status" class="sr-only">
      {{ copiedHash ? 'Empreinte copiée.' : manualCopy ? 'La copie a échoué.' : '' }}
    </p>

    <CopyField
      v-if="manualCopy"
      label="La copie a échoué. Sélectionnez l’empreinte, puis copiez-la à la main."
      :value="manualCopy"
    />

    <div v-if="rows.length" ref="tableEl" role="region" aria-label="Liste des événements" tabindex="-1">
      <DataTable caption="Événements d’appel" :columns="columns" :rows="rows" row-key="id">
        <template #cell-time="{ row }">
          <time :datetime="row.occurredAt" class="num">{{ formatEventTime(row.occurredAt) }}</time>
        </template>
        <template #cell-member="{ row }">
          <span class="break-all">{{ row.memberEmail }}</span>
        </template>
        <template #cell-prefix="{ row }">
          <span class="whitespace-nowrap font-mono num">{{ prefixLabel(row.prefix) }}</span>
        </template>
        <template #cell-status="{ row }">
          <StatusPill :tone="STATUSES[row.action].tone">
            <template v-if="STATUSES[row.action].icon" #icon>
              <NmccIcon :name="STATUSES[row.action].icon!" :size="16" />
            </template>
            {{ STATUSES[row.action].label }}
          </StatusPill>
        </template>
        <template #cell-hash="{ row }">
          <span v-if="row.hash" class="inline-flex items-center gap-xs">
            <span class="font-mono text-system-on-surface-variant">{{ row.hash.slice(0, 8) }}…</span>
            <button
              type="button"
              class="h-9 w-9 inline-flex cursor-pointer items-center justify-center rounded-full text-system-on-surface-variant state-layer max-md:h-11 max-md:w-11"
              :aria-label="`Copier l’empreinte ${row.hash.slice(0, 8)}`"
              @click="copyHash(row.hash)"
            >
              <NmccIcon :name="copiedHash === row.hash ? 'check' : 'copy'" :size="18" />
            </button>
          </span>
          <span v-else>—</span>
        </template>
        <template #cell-actions="{ row }">
          <div v-if="revealed[row.id] !== undefined" class="flex flex-wrap items-center justify-end gap-sm">
            <span class="whitespace-nowrap font-mono num">{{ revealedNumber(row.id) }}</span>
            <StatusPill tone="info">
              Révélé · consigné
            </StatusPill>
            <Button variant="text" size="sm" :data-row-action="row.id" @click="hide(row.id)">
              Masquer<span class="sr-only"> le numéro de {{ formatEventTime(row.occurredAt) }}</span>
            </Button>
          </div>
          <div v-else class="flex flex-col items-end">
            <span v-if="row.reveal" class="text-body-sm text-system-on-surface-variant num">
              Déjà révélé le {{ formatDay(row.reveal.at) }} par {{ row.reveal.by ?? 'un compte supprimé' }}
            </span>
            <Button variant="text" size="sm" :data-row-action="row.id" @click="askReveal(row)">
              Révéler le numéro<span class="sr-only"> de l’appel de {{ formatEventTime(row.occurredAt) }}</span>
            </Button>
          </div>
        </template>
      </DataTable>
    </div>

    <template v-else-if="data">
      <EmptyState v-if="filtered" title="Aucun événement ne correspond">
        Aucun appel récent ne correspond à ces filtres.
        <template #action>
          <Button variant="tonal" @click="clearFilters">
            Effacer les filtres
          </Button>
        </template>
      </EmptyState>
      <EmptyState v-else title="Aucun événement">
        <template #illustration>
          <NmccIllustration name="repos" />
        </template>
        Les appels filtrés sur les téléphones des membres apparaîtront ici.
      </EmptyState>
    </template>

    <Dialog
      v-model:open="dialogOpen"
      title="Révéler le numéro de cet appel ?"
      confirm-label="Révéler le numéro"
      :busy="revealing"
      @confirm="reveal"
    >
      <template v-if="candidate">
        <p>
          Appel {{ STATUSES[candidate.action].word }} {{ eventMoment(candidate.occurredAt) }} sur le téléphone de
          <strong class="break-all">{{ candidate.memberEmail }}</strong>, préfixe
          <span class="font-mono">{{ prefixLabel(candidate.prefix) }}</span>.
        </p>
        <p class="mt-md">
          La révélation est consignée : votre compte ({{ user?.email }}), cet événement, la date et l’heure.
          Le numéro s’affiche sur cette ligne et vous pourrez le masquer.
        </p>
      </template>
    </Dialog>
  </div>
</template>
