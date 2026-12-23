<script setup lang="ts">
definePageMeta({
  middleware: 'admin',
})
useHead({ title: 'Membres et invitations' })

interface Member extends Record<string, unknown> {
  id: string
  email: string
  role: string
  createdAt: string
}

interface Invite extends Record<string, unknown> {
  id: string
  email: string | null
  expiresAt: string
  state: 'pending' | 'used' | 'expired'
  usedByEmail: string | null
  url: string | null
}

const DAYS_ERROR = 'La durée doit être un nombre entier entre 1 et 365.'
const STATES = {
  pending: { label: 'En attente', tone: 'watch' },
  used: { label: 'Utilisée', tone: 'info' },
  expired: { label: 'Expirée', tone: 'neutral' },
} as const

const { apiFetch, errorMessage } = useApi()
const { user } = useAdminSession()
const toast = useToast()

const tab = ref('members')
const dialogOpen = ref(false)
const candidate = ref<Invite | null>(null)
const revoking = ref(false)
const actionFailure = ref('')

const members = usePolledApi<{ members: Member[] }>('/api/admin/members', () => dialogOpen.value)
const invitations = usePolledApi<{ invites: Invite[] }>('/api/invites', () => dialogOpen.value)
const memberRows = computed(() => members.data.value?.members ?? [])
const inviteRows = computed(() => invitations.data.value?.invites ?? [])
const pendingCount = computed(() => inviteRows.value.filter(i => i.state === 'pending').length)
const failure = computed(() => members.failure.value || invitations.failure.value)
const loaded = computed(() => !!members.data.value && !!invitations.data.value)

function reload() {
  return Promise.all([members.load(), invitations.load()])
}

const tabs = [
  { value: 'members', label: 'Membres' },
  { value: 'invitations', label: 'Invitations' },
]
const memberColumns = [
  { key: 'email', label: 'Adresse e-mail', rowHeading: true },
  { key: 'role', label: 'Rôle' },
  { key: 'joined', label: 'Inscrit le' },
]
const inviteColumns = [
  { key: 'recipient', label: 'Destinataire', rowHeading: true },
  { key: 'expires', label: 'Expire le' },
  { key: 'state', label: 'État' },
  { key: 'actions', label: 'Actions', hideLabel: true, align: 'end' as const },
]

const recipient = (invite: Invite) => invite.email ?? 'Sans destinataire'
/** Ends a sentence or a hidden label: "… de lea@example.com". */
const whose = (invite: Invite | null) => invite?.email ? `de ${invite.email}` : 'sans destinataire'

// Creation form
const email = ref('')
const expiresInDays = ref('7')
const creating = ref(false)
const createFailure = ref('')
const daysError = ref('')
const emailError = ref('')
const form = ref<HTMLFormElement | null>(null)
const created = ref<{ id: string, url: string, email: string | null, expiresAt: string } | null>(null)
const createdTitle = ref<HTMLElement | null>(null)

function input(name: 'email' | 'expiresInDays') {
  return form.value?.querySelector<HTMLInputElement>(`input[name="${name}"]`)
}

/** The header button leaves with its tab: the focus moves to what it opened. */
async function startInvite() {
  tab.value = 'invitations'
  await nextTick()
  const target = input('email') ?? createdTitle.value
  target?.focus()
}

async function createAnother() {
  created.value = null
  await nextTick()
  input('email')?.focus()
}

async function onSubmit() {
  if (creating.value)
    return
  createFailure.value = ''
  emailError.value = ''
  daysError.value = ''
  // Rendered empty first, so that the same message is announced again.
  await nextTick()
  const days = Number(expiresInDays.value.trim())
  // The form is `novalidate`: the browser's own e-mail rule is read here.
  if (input('email')?.validity.valid === false)
    emailError.value = 'Saisissez une adresse e-mail complète, ou laissez le champ vide.'
  if (!Number.isInteger(days) || days < 1 || days > 365)
    daysError.value = DAYS_ERROR
  if (emailError.value || daysError.value) {
    await nextTick()
    input(emailError.value ? 'email' : 'expiresInDays')?.focus()
    return
  }
  creating.value = true
  try {
    const res = await apiFetch<{ url: string, invite: { id: string, email: string | null, expiresAt: string } }>('/api/invites', {
      method: 'POST',
      body: { email: email.value.trim() || undefined, expiresInDays: days },
    })
    created.value = { ...res.invite, url: res.url }
    email.value = ''
    await invitations.load()
    // The form is replaced by the panel: focus would otherwise be lost.
    await nextTick()
    createdTitle.value?.focus()
  }
  catch (e: unknown) {
    createFailure.value = errorMessage(e)
  }
  finally {
    creating.value = false
  }
}

// Copy a pending link from its row
const copiedId = ref('')
const manualCopy = ref<Invite | null>(null)
const manualCopyEl = ref<HTMLElement | null>(null)
const COPY_FAILED = 'La copie a échoué. Sélectionnez le lien, puis copiez-le à la main.'
let copiedTimer: ReturnType<typeof setTimeout> | undefined
onUnmounted(() => clearTimeout(copiedTimer))

async function copyLink(invite: Invite) {
  clearTimeout(copiedTimer)
  copiedId.value = ''
  manualCopy.value = null
  try {
    await navigator.clipboard.writeText(invite.url ?? '')
    copiedId.value = invite.id
    copiedTimer = setTimeout(() => (copiedId.value = ''), 2000)
  }
  catch {
    // The clipboard is refused on a plain-HTTP instance: show the link to select.
    manualCopy.value = invite
    await nextTick()
    manualCopyEl.value?.focus()
  }
}

// Revoke
const listEl = ref<HTMLElement | null>(null)

function askRevoke(invite: Invite) {
  candidate.value = invite
  dialogOpen.value = true
}

async function revoke() {
  const invite = candidate.value
  if (!invite || revoking.value)
    return
  revoking.value = true
  actionFailure.value = ''
  let revoked = false
  try {
    await apiFetch(`/api/invites/${invite.id}`, { method: 'DELETE' })
    revoked = true
    if (created.value?.id === invite.id)
      created.value = null
    if (manualCopy.value?.id === invite.id)
      manualCopy.value = null
    toast.show({ text: `Invitation ${whose(invite)} révoquée` })
  }
  catch (e: unknown) {
    actionFailure.value = errorMessage(e)
  }
  finally {
    // Closed first: the reload below is ignored while the dialog is open.
    dialogOpen.value = false
    // Freed before the reload: a dialog opened from another row meanwhile is not busy.
    revoking.value = false
    await invitations.load()
    // The row that opened the dialog is gone: keep the focus in the list,
    // unless another dialog was opened during the reload.
    if (revoked && !dialogOpen.value)
      listEl.value?.focus()
  }
}
</script>

<template>
  <div class="flex flex-col gap-lg max-w-5xl">
    <PageHeader
      title="Membres et invitations"
      description="Les comptes de l’instance et les invitations en cours. On ne rejoint l’instance que sur invitation."
    >
      <template v-if="tab === 'members'" #action>
        <Button @click="startInvite">
          Inviter un membre
        </Button>
      </template>
    </PageHeader>

    <Banner v-if="actionFailure" tone="error">
      {{ actionFailure }}
    </Banner>
    <Banner v-if="failure" :tone="loaded ? 'watch' : 'error'">
      {{ loaded ? `Données non actualisées. ${failure}` : failure }}
      <template #action>
        <Button variant="text" size="sm" @click="reload">
          Réessayer
        </Button>
      </template>
    </Banner>

    <Tabs v-model="tab" :tabs="tabs" label="Membres et invitations">
      <template #tab="{ tab: item }">
        {{ item.label }}
        <StatusPill v-if="item.value === 'members' && memberRows.length">
          <span class="num">{{ memberRows.length }}</span>
        </StatusPill>
        <StatusPill v-else-if="item.value === 'invitations' && pendingCount" tone="watch">
          <span class="num">{{ pendingCount }}</span> en attente
        </StatusPill>
      </template>

      <template #panel-members>
        <DataTable v-if="members.data.value" caption="Membres de l’instance" :columns="memberColumns" :rows="memberRows" row-key="id">
          <template #cell-email="{ row }">
            <span class="break-all">
              {{ row.email }}
              <span v-if="row.email === user?.email" class="text-system-on-surface-variant">(vous)</span>
            </span>
          </template>
          <template #cell-role="{ row }">
            <StatusPill v-if="row.role === 'admin'" tone="info">
              Administrateur
            </StatusPill>
            <span v-else>Membre</span>
          </template>
          <template #cell-joined="{ row }">
            <span class="num">{{ formatDay(row.createdAt) }}</span>
          </template>
        </DataTable>
        <p v-else-if="!failure" class="text-system-on-surface-variant">
          Chargement…
        </p>
      </template>

      <template #panel-invitations>
        <div class="flex flex-col gap-lg">
          <section
            v-if="created"
            class="flex flex-col gap-md border border-system-outline-variant rounded-card p-md"
            aria-labelledby="created-title"
          >
            <h2 id="created-title" ref="createdTitle" tabindex="-1" class="break-words text-title-md text-system-on-surface">
              Invitation créée{{ created.email ? ` pour ${created.email}` : '' }}
            </h2>
            <CopyField label="Lien d’invitation" :value="created.url" action-label="Copier le lien" copied-text="Lien copié." />
            <p class="text-body-sm text-system-on-surface-variant">
              Transmettez ce lien{{ created.email ? ` à ${created.email}` : '' }} : aucun e-mail n’est envoyé.
              Il sert une seule fois et expire le {{ formatDay(created.expiresAt) }}.
              Il reste disponible dans le tableau ci-dessous.
            </p>
            <div>
              <Button variant="text" @click="createAnother">
                Créer une autre invitation
              </Button>
            </div>
          </section>

          <form
            v-else
            ref="form"
            class="flex flex-col gap-md border border-system-outline-variant rounded-card p-md"
            aria-labelledby="invite-title"
            novalidate
            @submit.prevent="onSubmit"
          >
            <h2 id="invite-title" class="text-title-md text-system-on-surface">
              Inviter un membre
            </h2>
            <div class="grid gap-md md:grid-cols-2">
              <Field
                v-model="email"
                label="E-mail (optionnel)"
                type="email"
                name="email"
                autocomplete="off"
                :spellcheck="false"
                supporting-text="Aucun e-mail n’est envoyé : transmettez le lien vous-même."
                :error="emailError"
              />
              <Field
                v-model="expiresInDays"
                label="Expire dans (jours)"
                type="number"
                name="expiresInDays"
                inputmode="numeric"
                autocomplete="off"
                supporting-text="Entre 1 et 365 jours."
                :error="daysError"
              />
            </div>
            <!-- Also heard when the invalid input already has the focus. -->
            <p role="alert" class="sr-only">
              {{ emailError }} {{ daysError }}
            </p>
            <Banner v-if="createFailure" tone="error">
              {{ createFailure }}
            </Banner>
            <div>
              <Button type="submit" :busy="creating">
                Créer une invitation
              </Button>
            </div>
          </form>

          <div v-if="manualCopy?.url" ref="manualCopyEl" tabindex="-1" class="flex flex-col gap-xs">
            <p class="text-body-sm text-system-error">
              {{ COPY_FAILED }}
            </p>
            <CopyField
              :label="`Lien d’invitation ${whose(manualCopy)}`"
              :value="manualCopy.url"
              action-label="Copier le lien"
              copied-text="Lien copié."
            />
          </div>

          <div v-if="invitations.data.value" ref="listEl" role="region" aria-label="Liste des invitations" tabindex="-1">
            <DataTable v-if="inviteRows.length" caption="Invitations" :columns="inviteColumns" :rows="inviteRows" row-key="id">
              <template #cell-recipient="{ row }">
                <div class="break-all">
                  <span :class="row.email ? '' : 'text-system-on-surface-variant'">{{ recipient(row) }}</span>
                  <span v-if="row.usedByEmail && row.usedByEmail !== row.email" class="block text-system-on-surface-variant">
                    compte créé : {{ row.usedByEmail }}
                  </span>
                </div>
              </template>
              <template #cell-expires="{ row }">
                <span class="num">{{ formatDay(row.expiresAt) }}</span>
              </template>
              <template #cell-state="{ row }">
                <StatusPill :tone="STATES[row.state].tone">
                  {{ STATES[row.state].label }}
                </StatusPill>
              </template>
              <template #cell-actions="{ row }">
                <div v-if="row.state !== 'used'" class="flex flex-wrap justify-end gap-sm">
                  <Button v-if="row.url" variant="text" size="sm" @click="copyLink(row)">
                    {{ copiedId === row.id ? 'Lien copié' : 'Copier le lien' }}<span class="sr-only"> {{ whose(row) }}</span>
                  </Button>
                  <Button variant="danger-text" size="sm" @click="askRevoke(row)">
                    Révoquer<span class="sr-only"> l’invitation {{ whose(row) }}</span>
                  </Button>
                </div>
              </template>
            </DataTable>
            <EmptyState v-else title="Aucune invitation">
              Les invitations créées apparaîtront ici.
            </EmptyState>
          </div>
          <p v-else-if="!failure" class="text-system-on-surface-variant">
            Chargement…
          </p>
        </div>
      </template>
    </Tabs>

    <!-- Always rendered: a live region must exist before its text changes. -->
    <p role="status" class="sr-only">
      {{ copiedId ? 'Lien d’invitation copié.' : manualCopy ? COPY_FAILED : '' }}
    </p>

    <Dialog
      v-model:open="dialogOpen"
      :title="`Révoquer l’invitation ${whose(candidate)} ?`"
      confirm-label="Révoquer"
      danger
      :busy="revoking"
      @confirm="revoke"
    >
      <p>Le lien cessera de fonctionner tout de suite. Cette action est définitive : pour inviter à nouveau, créez une autre invitation.</p>
    </Dialog>
  </div>
</template>
