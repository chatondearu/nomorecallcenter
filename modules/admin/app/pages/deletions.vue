<script setup lang="ts">
definePageMeta({
  middleware: 'admin',
})
useHead({ title: 'Suppression de comptes' })

type Mode = 'request' | 'immediate'

interface DeletionRequest extends Record<string, unknown> {
  id: string
  email: string
  requestedAt: string
  deadline: string
}

const MODES = [
  { value: 'request', label: 'Sur demande', description: 'Le membre demande, vous supprimez le compte dans le mois.' },
  { value: 'immediate', label: 'Immédiat', description: 'Le membre supprime son compte lui-même, avec son mot de passe.' },
] as const

const { apiFetch, errorMessage } = useApi()
const toast = useToast()

const dialogOpen = ref(false)
const candidate = ref<DeletionRequest | null>(null)
const deleting = ref(false)
const saving = ref(false)
const actionFailure = ref('')

const { data, failure, load } = usePolledApi<{ mode: Mode, requests: DeletionRequest[] }>(
  '/api/admin/deletion-requests',
  () => dialogOpen.value || saving.value,
)

// What the radios show: the server's mode, or the one being saved.
const mode = ref<Mode>('request')
watch(() => data.value?.mode, (next) => {
  if (next)
    mode.value = next
}, { immediate: true })

const columns = [
  { key: 'email', label: 'Adresse e-mail', rowHeading: true },
  { key: 'requested', label: 'Demandée le' },
  { key: 'deadline', label: 'À traiter avant le' },
  { key: 'actions', label: 'Actions', hideLabel: true, align: 'end' as const },
]

const overdue = (request: DeletionRequest) => new Date(request.deadline).getTime() < Date.now()

async function saveMode() {
  saving.value = true
  actionFailure.value = ''
  try {
    await apiFetch('/api/admin/deletion-mode', { method: 'PUT', body: { mode: mode.value } })
    toast.show({ text: 'Mode de suppression enregistré' })
  }
  catch (e: unknown) {
    actionFailure.value = errorMessage(e)
    mode.value = data.value?.mode ?? 'request'
  }
  finally {
    // Freed first: the reload below is ignored while saving.
    saving.value = false
    await load()
  }
}

function askDelete(request: DeletionRequest) {
  candidate.value = request
  dialogOpen.value = true
}

async function remove() {
  const request = candidate.value
  if (!request || deleting.value)
    return
  deleting.value = true
  actionFailure.value = ''
  try {
    await apiFetch(`/api/admin/deletion-requests/${request.id}`, { method: 'DELETE' })
    toast.show({ text: `Compte de ${request.email} supprimé` })
  }
  catch (e: unknown) {
    actionFailure.value = errorMessage(e)
  }
  finally {
    // Closed first: the reload below is ignored while the dialog is open.
    dialogOpen.value = false
    deleting.value = false
    await load()
  }
}
</script>

<template>
  <div class="flex flex-col gap-lg max-w-5xl">
    <PageHeader
      title="Suppression de comptes"
      description="Comment les membres suppriment leur compte, et les demandes à traiter. Aucun e-mail n’est envoyé : consultez cette page."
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

    <template v-if="data">
      <fieldset class="flex flex-col gap-sm rounded-card border border-system-outline-variant p-md" :disabled="saving">
        <legend class="px-xs text-title-md">
          Mode
        </legend>
        <label v-for="option in MODES" :key="option.value" class="min-h-target flex cursor-pointer items-center gap-md">
          <input v-model="mode" type="radio" name="deletion-mode" :value="option.value" class="min-h-target w-5 shrink-0" @change="saveMode">
          <span class="flex flex-col">
            <span class="text-label-lg">{{ option.label }}</span>
            <span class="text-system-on-surface-variant">{{ option.description }}</span>
          </span>
        </label>
      </fieldset>

      <section class="flex flex-col gap-sm" aria-labelledby="requests-title">
        <h2 id="requests-title" class="text-title-md">
          Demandes en attente
        </h2>
        <DataTable v-if="data.requests.length" caption="Demandes de suppression en attente" :columns="columns" :rows="data.requests" row-key="id">
          <template #cell-email="{ row }">
            <span class="break-all">{{ row.email }}</span>
          </template>
          <template #cell-requested="{ row }">
            <span class="num">{{ formatDay(row.requestedAt) }}</span>
          </template>
          <template #cell-deadline="{ row }">
            <span class="num">{{ formatDay(row.deadline) }}</span>
            <StatusPill v-if="overdue(row)" tone="blocked">
              En retard
            </StatusPill>
          </template>
          <template #cell-actions="{ row }">
            <Button variant="danger-text" size="sm" @click="askDelete(row)">
              Supprimer<span class="sr-only"> le compte de {{ row.email }}</span>
            </Button>
          </template>
        </DataTable>
        <EmptyState v-else title="Aucune demande en attente">
          Les demandes des membres apparaîtront ici.
        </EmptyState>
      </section>
    </template>

    <Dialog
      v-model:open="dialogOpen"
      :title="`Supprimer le compte de ${candidate?.email ?? ''} ?`"
      confirm-label="Supprimer le compte"
      danger
      :busy="deleting"
      @confirm="remove"
    >
      <p>Le compte, son historique d’appels, ses règles et ses propositions sont supprimés. Cette action est définitive.</p>
      <p class="mt-md">
        Les traces de révélation et les numéros approuvés dans la liste partagée sont conservés, sans lien avec le compte.
      </p>
    </Dialog>
  </div>
</template>
