/**
 * A page resource read in the browser every 5 s. A failed read keeps the last data.
 * While `paused` is true (a dialog is open) nothing is read or replaced.
 */
export function usePolledApi<T>(path: string | (() => string), paused: () => boolean = () => false) {
  const { apiFetch, errorMessage } = useApi()
  const route = useRoute()
  const data = shallowRef<T | null>(null)
  const updatedAt = ref('')
  const failure = ref('')
  // Only the newest read may write: a slow poll must not restore a row already decided.
  let latest = 0
  let inFlight = 0

  async function load() {
    const call = ++latest
    inFlight++
    try {
      const next = await apiFetch<T>(typeof path === 'function' ? path() : path)
      if (call !== latest || paused())
        return
      data.value = next
      failure.value = ''
      updatedAt.value = new Date().toLocaleTimeString('fr-FR')
    }
    catch (e: unknown) {
      if (call !== latest)
        return
      failure.value = errorMessage(e)
      // Retrying cannot help an expired session.
      if ((e as { statusCode?: number }).statusCode === 401)
        await navigateTo({ path: '/login', query: { redirect: route.path } })
    }
    finally {
      inFlight--
    }
  }

  let timer: ReturnType<typeof setInterval> | undefined
  onMounted(() => {
    void load()
    timer = setInterval(() => {
      // A tick over a hanging read would supersede it, and its timeout would never be reported.
      if (!paused() && !inFlight)
        void load()
    }, 5000)
  })
  onUnmounted(() => {
    if (timer)
      clearInterval(timer)
  })

  return { data, updatedAt, failure, load }
}
