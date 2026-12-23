import { afterEach, describe, expect, it, vi } from 'vitest'
import { ref, shallowRef } from 'vue'
import { apiErrorMessage } from '../../../shared/app/utils/apiErrorMessage'
import { useApi } from './useApi'
import { usePolledApi } from './usePolledApi'

/** What `$fetch` raises when `timeout` expires: a FetchError without status. */
const timedOut = Object.assign(new Error('The operation was aborted due to timeout'), { name: 'FetchError' })

/** Stubs the Nuxt auto-imports the composables use. */
function stubNuxt($fetch: ReturnType<typeof vi.fn>) {
  vi.stubGlobal('$fetch', $fetch)
  vi.stubGlobal('useRuntimeConfig', () => ({ public: {} }))
  vi.stubGlobal('apiErrorMessage', apiErrorMessage)
  vi.stubGlobal('useApi', useApi)
  vi.stubGlobal('useRoute', () => ({ path: '/' }))
  vi.stubGlobal('ref', ref)
  vi.stubGlobal('shallowRef', shallowRef)
}

afterEach(() => {
  vi.useRealTimers()
  vi.restoreAllMocks()
  vi.unstubAllGlobals()
})

describe('apiFetch', () => {
  it('has a default timeout that a caller can replace', async () => {
    const $fetch = vi.fn().mockResolvedValue({})
    stubNuxt($fetch)
    const { apiFetch } = useApi()

    await apiFetch('/api/me')
    expect($fetch).toHaveBeenLastCalledWith('/api/me', expect.objectContaining({ timeout: 15_000 }))

    await apiFetch('/api/me', { timeout: 1000 })
    expect($fetch).toHaveBeenLastCalledWith('/api/me', expect.objectContaining({ timeout: 1000 }))
  })
})

describe('usePolledApi', () => {
  it('does not poll over a pending read, so its timeout is reported', async () => {
    vi.useFakeTimers()
    vi.spyOn(console, 'warn').mockImplementation(() => {})
    let fail!: (error: Error) => void
    const $fetch = vi.fn(() => new Promise((_, reject) => (fail = reject)))
    stubNuxt($fetch)
    let mounted!: () => void
    let unmounted!: () => void
    vi.stubGlobal('onMounted', (hook: () => void) => (mounted = hook))
    vi.stubGlobal('onUnmounted', (hook: () => void) => (unmounted = hook))

    const { failure } = usePolledApi('/api/invites')
    mounted()
    await vi.advanceTimersByTimeAsync(15_000)
    expect($fetch).toHaveBeenCalledTimes(1)

    fail(timedOut)
    await vi.advanceTimersByTimeAsync(0)
    expect(failure.value).toBe('Le serveur ne répond pas. Vérifiez votre connexion, puis réessayez.')

    await vi.advanceTimersByTimeAsync(5000)
    expect($fetch).toHaveBeenCalledTimes(2)
    unmounted()
  })
})
