export interface AdminUser {
  id: string
  email: string
  name: string
  role: string
}

export function useAdminSession() {
  const user = useState<AdminUser | null>('admin-user', () => null)
  const { apiFetch } = useApi()

  async function refresh(): Promise<AdminUser | null> {
    try {
      const res = await apiFetch<{ user: AdminUser }>('/api/me')
      user.value = res.user
      return res.user
    }
    catch {
      user.value = null
      return null
    }
  }

  async function signIn(email: string, password: string) {
    await apiFetch('/api/auth/sign-in/email', {
      method: 'POST',
      body: { email, password },
    })
    return refresh()
  }

  /** First-run setup: the server gives the first account the admin role and a session. */
  async function signUp(name: string, email: string, password: string) {
    await apiFetch('/api/auth/sign-up/email', {
      method: 'POST',
      body: { name, email, password },
    })
    return refresh()
  }

  /** `null` when the instance cannot be read: nothing is known, nothing should redirect. */
  async function readNeedsSetup(): Promise<boolean | null> {
    try {
      const res = await apiFetch<{ needsSetup: boolean }>('/api/setup')
      return res.needsSetup
    }
    catch {
      return null
    }
  }

  async function signOut() {
    try {
      await apiFetch('/api/auth/sign-out', { method: 'POST' })
    }
    catch {
      // ignore — clear local state anyway
    }
    user.value = null
  }

  const isAdmin = computed(() => user.value?.role === 'admin')

  return { user, isAdmin, refresh, signIn, signUp, readNeedsSetup, signOut }
}
