<script setup lang="ts">
definePageMeta({
  middleware: 'admin',
})
useHead({ title: 'Liste partagée' })

interface Entry extends Record<string, unknown> {
  id: string
  pattern: string
  fullNumber: boolean
  addedAt: string
  approvedByEmail: string | null
  proposedByEmail: string | null
  blockedCalls30d: number | null
  blockedCallsExact: boolean
}

const { apiFetch, errorMessage } = useApi()
const toast = useToast()

const dialogOpen = ref(false)
const candidate = ref<Entry | null>(null)
const busy = ref(false)
const actionFailure = ref('')

const { data, failure, load } = usePolledApi<{ memberCount: number, listEnabled: boolean, entries: Entry[] }>(
  '/api/admin/list-entries',
  () => dialogOpen.value,
)

const columns = [
  { key: 'pattern', label: 'Motif', rowHeading: true },
  { key: 'added', label: 'Ajouté le' },
  { key: 'approver', label: 'Approuvé par' },
  { key: 'calls', label: 'Appels bloqués, 30 j', align: 'end' as const },
  { key: 'actions', label: 'Actions', hideLabel: true, align: 'end' as const },
]

const summary = computed(() => {
  const n = data.value?.entries.length ?? 0
  const m = data.value?.memberCount ?? 0
  const who = m > 1 ? `des ${m} membres` : 'du membre'
  const count = `${n} ${n > 1 ? 'motifs' : 'motif'}`
  return data.value?.listEnabled === false
    ? `${count} · liste désactivée`
    : `${count} · appliqués sur le téléphone ${who} à chaque synchronisation`
})

const effect = computed(() => {
  const entry = candidate.value
  if (!entry)
    return ''
  const name = formatPattern(entry.pattern)
  return entry.fullNumber
    ? `Le numéro ${name} ne sera plus bloqué par la liste partagée`
    : `Les numéros qui commencent par ${name} ne seront plus bloqués par la liste partagée`
})

function askRemoval(entry: Entry) {
  candidate.value = entry
  dialogOpen.value = true
}

async function remove() {
  const entry = candidate.value
  if (!entry || busy.value)
    return
  busy.value = true
  actionFailure.value = ''
  try {
    await apiFetch(`/api/admin/list-entries/${entry.id}`, { method: 'DELETE' })
    toast.show({ text: `${formatPattern(entry.pattern)} retiré de la liste partagée` })
  }
  catch (e: unknown) {
    actionFailure.value = errorMessage(e)
  }
  finally {
    // Closed first: the reload below is ignored while the dialog is open.
    dialogOpen.value = false
    // Freed before the reload: a dialog opened from another row meanwhile is not busy.
    busy.value = false
    await load()
  }
}
</script>

<template>
  <div class="flex flex-col gap-lg max-w-5xl">
    <PageHeader
      title="Liste partagée"
      description="Motifs approuvés en modération, bloqués sur le téléphone de tous les membres. Une liste entière s’active ou se désactive sur la page Listes."
    >
      <template #action>
        <Button variant="outlined" to="/proposals">
          Examiner les propositions
        </Button>
      </template>
    </PageHeader>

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
    <Banner v-if="data && !data.listEnabled" tone="watch">
      La liste « Propositions des membres » est désactivée : ces motifs ne sont pas bloqués.
      <template #action>
        <Button variant="text" size="sm" to="/lists">
          Voir les listes
        </Button>
      </template>
    </Banner>

    <p v-if="!data && !failure" class="text-system-on-surface-variant">
      Chargement…
    </p>

    <EmptyState v-else-if="data && !data.entries.length" title="Aucun motif dans la liste partagée">
      <template #illustration>
        <NmccIllustration name="regles" />
      </template>
      Un motif apparaît ici après son approbation en modération.
    </EmptyState>

    <template v-else-if="data">
      <p class="text-system-on-surface-variant num">
        {{ summary }}
      </p>
      <DataTable caption="Motifs de la liste partagée" :columns="columns" :rows="data.entries" row-key="id">
        <template #cell-pattern="{ row }">
          <div>
            <span class="font-mono text-title-md">{{ formatPattern(row.pattern) }}</span>
            <span class="block text-system-on-surface-variant">{{ describePattern(row.pattern, row.fullNumber) }}</span>
          </div>
        </template>
        <template #cell-added="{ row }">
          <span class="num">{{ formatDay(row.addedAt) }}</span>
        </template>
        <template #cell-approver="{ row }">
          <div class="break-all">
            {{ row.approvedByEmail ?? 'Compte supprimé' }}
            <span v-if="row.proposedByEmail" class="block text-system-on-surface-variant">proposé par {{ row.proposedByEmail }}</span>
          </div>
        </template>
        <template #cell-calls="{ row }">
          <span class="num">{{ formatCallCount(row.blockedCalls30d, row.blockedCallsExact) }}</span>
        </template>
        <template #cell-actions="{ row }">
          <Button variant="danger-text" size="sm" @click="askRemoval(row)">
            Retirer<span class="sr-only"> {{ formatPattern(row.pattern) }}</span>
          </Button>
        </template>
      </DataTable>
    </template>

    <Dialog
      v-model:open="dialogOpen"
      :title="`Retirer ${formatPattern(candidate?.pattern ?? '')} de la liste partagée ?`"
      confirm-label="Retirer de la liste"
      danger
      :busy="busy"
      @confirm="remove"
    >
      <p>{{ effect }}, dès la prochaine synchronisation des téléphones.</p>
      <p class="mt-md">
        Les règles personnelles des membres ne changent pas. Pour remettre ce motif, il faudra une nouvelle proposition.
      </p>
    </Dialog>
  </div>
</template>
