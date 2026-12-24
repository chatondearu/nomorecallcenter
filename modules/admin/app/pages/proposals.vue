<script setup lang="ts">
definePageMeta({
  middleware: 'admin',
})
useHead({ title: 'Modération' })

interface Proposal extends Record<string, unknown> {
  id: string
  pattern: string
  fullNumber: boolean
  status: 'pending' | 'approved' | 'rejected'
  proposedByEmail: string | null
  proposerCount: number | null
  matchingCalls30d: number | null
  matchingCallsExact: boolean
  listed: boolean
  reviewedByEmail: string | null
  reviewedAt: string | null
  createdAt: string
}

const { apiFetch, errorMessage } = useApi()
const toast = useToast()

const tab = ref('pending')
const dialogOpen = ref(false)
const candidate = ref<Proposal | null>(null)
const busyId = ref<string | null>(null)
const actionFailure = ref('')

const { data, updatedAt, failure, load } = usePolledApi<{ memberCount: number, listEnabled: boolean, proposals: Proposal[] }>(
  '/api/proposals?status=all',
  () => dialogOpen.value,
)

const pending = computed(() => (data.value?.proposals ?? [])
  .filter(p => p.status === 'pending')
  .sort((a, b) => a.createdAt.localeCompare(b.createdAt)))
const decided = computed(() => (data.value?.proposals ?? [])
  .filter(p => p.status !== 'pending')
  .sort((a, b) => (b.reviewedAt ?? '').localeCompare(a.reviewedAt ?? '')))

const tabs = [
  { value: 'pending', label: 'En attente' },
  { value: 'done', label: 'Traitées' },
]

const pendingColumns = [
  { key: 'pattern', label: 'Motif', rowHeading: true },
  { key: 'proposer', label: 'Proposé par' },
  { key: 'calls', label: 'Appels correspondants, 30 j', align: 'end' as const },
  { key: 'received', label: 'Reçue' },
  { key: 'actions', label: 'Décision', hideLabel: true, align: 'end' as const },
]
const decidedColumns = [
  { key: 'pattern', label: 'Motif', rowHeading: true },
  { key: 'decision', label: 'Décision' },
  { key: 'by', label: 'Par' },
  { key: 'on', label: 'Le' },
  { key: 'actions', label: 'Suite', hideLabel: true, align: 'end' as const },
]

const reach = computed(() => {
  const p = candidate.value
  if (!p)
    return ''
  return p.fullNumber
    ? `Le numéro ${formatPattern(p.pattern)}`
    : `Tous les numéros qui commencent par ${formatPattern(p.pattern)}`
})
const members = computed(() => {
  const n = data.value?.memberCount ?? 0
  return n > 1 ? `des ${n} membres` : 'du membre'
})
const broad = computed(() => !!candidate.value && isBroadPattern(candidate.value.pattern, candidate.value.fullNumber))
const coverage = computed(() => {
  const n = candidate.value ? patternCoverage(candidate.value.pattern) : null
  return n === null ? '' : `Il couvre ${coverageLabel(n)}, dont ceux de proches et de services légitimes.`
})

function otherProposers(count: number | null) {
  const others = (count ?? 1) - 1
  if (!others)
    return 'aucun autre membre'
  return others === 1 ? 'et 1 autre membre' : `et ${others} autres membres`
}

function askApproval(proposal: Proposal) {
  candidate.value = proposal
  dialogOpen.value = true
}

// The toast outlives the page: after leaving it, a failed undo has no banner to land in.
let gone = false
onUnmounted(() => {
  gone = true
})

/** Undo exactly the decision this toast reports. */
async function undo(id: string) {
  actionFailure.value = ''
  try {
    await apiFetch(`/api/proposals/${id}/reopen`, { method: 'POST' })
  }
  catch (e: unknown) {
    const text = `L’annulation a échoué. ${errorMessage(e)}`
    if (gone)
      toast.show({ text })
    else
      actionFailure.value = text
  }
  await load()
}

async function decide(proposal: Proposal, action: 'approve' | 'reject') {
  if (busyId.value)
    return
  busyId.value = proposal.id
  actionFailure.value = ''
  const name = formatPattern(proposal.pattern)
  try {
    await apiFetch(`/api/proposals/${proposal.id}/${action}`, { method: 'POST' })
    toast.show({
      text: action === 'approve' ? `${name} ajouté à la liste partagée` : `Proposition ${name} rejetée`,
      undo: () => void undo(proposal.id),
    })
  }
  catch (e: unknown) {
    actionFailure.value = errorMessage(e)
  }
  finally {
    // Closed first: the reload below is ignored while the dialog is open.
    dialogOpen.value = false
    await load()
    busyId.value = null
  }
}
</script>

<template>
  <div class="flex flex-col gap-lg max-w-5xl">
    <PageHeader
      title="Modération"
      description="Propositions des membres pour la liste partagée. Un motif approuvé est bloqué sur le téléphone de tous les membres."
    >
      <template #action>
        <Button variant="outlined" to="/shared-list">
          Voir la liste partagée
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
      La liste « Propositions des membres » est désactivée : un motif approuvé ne sera pas bloqué tant qu’elle reste désactivée.
      <template #action>
        <Button variant="text" size="sm" to="/lists">
          Voir les listes
        </Button>
      </template>
    </Banner>

    <p v-if="!data && !failure" class="text-system-on-surface-variant">
      Chargement…
    </p>

    <Tabs v-if="data" v-model="tab" :tabs="tabs" label="Propositions">
      <template #tab="{ tab: item }">
        {{ item.label }}
        <StatusPill v-if="item.value === 'pending' && pending.length" tone="watch">
          <span class="num">{{ pending.length }}</span>
        </StatusPill>
      </template>

      <template #panel-pending>
        <div class="flex flex-col gap-md">
          <p class="text-system-on-surface-variant num">
            Actualisation automatique · dernière à {{ updatedAt }}
          </p>

          <DataTable v-if="pending.length" caption="Propositions en attente" :columns="pendingColumns" :rows="pending" row-key="id">
            <template #cell-pattern="{ row }">
              <div>
                <span class="font-mono text-title-md">{{ formatPattern(row.pattern) }}</span>
                <StatusPill v-if="isBroadPattern(row.pattern, row.fullNumber)" tone="watch" class="ml-sm">
                  <NmccIcon name="error" :size="16" />
                  Préfixe large
                </StatusPill>
                <span class="block text-system-on-surface-variant">{{ describePattern(row.pattern, row.fullNumber) }}</span>
              </div>
            </template>
            <template #cell-proposer="{ row }">
              <div class="break-all">
                {{ row.proposedByEmail ?? 'Compte supprimé' }}
                <span class="block text-system-on-surface-variant">{{ otherProposers(row.proposerCount) }}</span>
              </div>
            </template>
            <template #cell-calls="{ row }">
              <span class="num">{{ formatCallCount(row.matchingCalls30d, row.matchingCallsExact) }}</span>
            </template>
            <template #cell-received="{ row }">
              <span class="num">{{ formatReceived(row.createdAt) }}</span>
            </template>
            <template #cell-actions="{ row }">
              <div class="flex flex-wrap justify-end gap-sm">
                <Button variant="tonal" size="sm" :disabled="busyId !== null" @click="askApproval(row)">
                  Approuver<span class="sr-only"> {{ formatPattern(row.pattern) }}</span>
                </Button>
                <Button variant="outlined" size="sm" :busy="busyId === row.id" :disabled="busyId !== null && busyId !== row.id" @click="decide(row, 'reject')">
                  Rejeter<span class="sr-only"> {{ formatPattern(row.pattern) }}</span>
                </Button>
              </div>
            </template>
          </DataTable>

          <EmptyState v-else title="Aucune proposition en attente">
            <template #illustration>
              <NmccIllustration name="repos" />
            </template>
            Les propositions des membres apparaîtront ici.
            <template #action>
              <Button variant="tonal" to="/shared-list">
                Voir la liste partagée
              </Button>
            </template>
          </EmptyState>
        </div>
      </template>

      <template #panel-done>
        <DataTable v-if="decided.length" caption="Propositions traitées" :columns="decidedColumns" :rows="decided" row-key="id">
          <template #cell-pattern="{ row }">
            <div>
              <span class="font-mono text-title-md">{{ formatPattern(row.pattern) }}</span>
              <span class="block text-system-on-surface-variant">{{ describePattern(row.pattern, row.fullNumber) }}</span>
            </div>
          </template>
          <template #cell-decision="{ row }">
            <StatusPill :tone="row.status === 'approved' ? 'info' : 'neutral'">
              {{ row.status === 'approved' ? 'Approuvée' : 'Rejetée' }}
            </StatusPill>
          </template>
          <template #cell-by="{ row }">
            <span class="break-all">{{ row.reviewedByEmail ?? 'Compte supprimé' }}</span>
          </template>
          <template #cell-on="{ row }">
            <span class="num">{{ row.reviewedAt ? formatDay(row.reviewedAt) : '—' }}</span>
          </template>
          <template #cell-actions="{ row }">
            <Button v-if="row.status === 'approved' && row.listed" variant="text" size="sm" to="/shared-list">
              Voir dans la liste partagée
            </Button>
          </template>
        </DataTable>
        <EmptyState v-else title="Aucune proposition traitée" />
      </template>
    </Tabs>

    <Dialog
      v-model:open="dialogOpen"
      :title="`${data?.listEnabled === false ? 'Approuver' : 'Bloquer'} ${formatPattern(candidate?.pattern ?? '')} pour tous les membres ?`"
      :confirm-label="data?.listEnabled === false ? 'Approuver sans bloquer' : 'Approuver et bloquer'"
      :busy="busyId !== null"
      @confirm="candidate && decide(candidate, 'approve')"
    >
      <p v-if="data?.listEnabled === false">
        La liste « Propositions des membres » est désactivée : ce motif sera ajouté mais ne bloquera aucun appel tant qu’elle reste désactivée.
      </p>
      <p v-else>
        {{ reach }} : rejet silencieux sur le téléphone {{ members }}, dès leur prochaine synchronisation.
      </p>
      <Banner v-if="broad" tone="watch" class="mt-md">
        <strong>Préfixe très large.</strong> {{ coverage }} Un préfixe plus long vise mieux.
      </Banner>
      <p class="mt-md">
        Vous pourrez retirer ce motif depuis la Liste partagée.
      </p>
    </Dialog>
  </div>
</template>
