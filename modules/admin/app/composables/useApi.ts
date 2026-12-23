/** A request without an answer must end, or the busy state around it never does. */
const TIMEOUT_MS = 15_000

/**
 * Fetch against the API. Default base is empty (Nitro proxies /api → API).
 */
export function useApi() {
  const config = useRuntimeConfig()
  const base = String(config.public.apiBase || '')

  async function apiFetch<T>(path: string, opts: Parameters<typeof $fetch<T>>[1] = {}) {
    const headers = import.meta.server
      ? useRequestHeaders(['cookie'])
      : undefined

    return $fetch<T>(`${base}${path}`, {
      credentials: 'include',
      timeout: TIMEOUT_MS,
      ...opts,
      headers: {
        ...(headers || {}),
        ...(opts?.headers as Record<string, string> | undefined),
      },
    })
  }

  /** French sentence to show; the server text only goes to the console. */
  function errorMessage(error: unknown): string {
    const err = error as { statusCode?: number, statusMessage?: string, data?: { message?: string } } | null
    console.warn('[api]', err?.statusCode, err?.data?.message || err?.statusMessage || error)
    return apiErrorMessage(error)
  }

  return { apiFetch, apiBase: base, errorMessage }
}
