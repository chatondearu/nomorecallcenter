export default defineNuxtRouteMiddleware(async (to) => {
  const { user, refresh, readNeedsSetup } = useAdminSession()
  // `/login` answers for itself when there is a session (it shows `?error=admin`).
  if (to.path === '/login' && user.value)
    return
  if (!user.value)
    await refresh()

  if (!user.value) {
    // A failed read (`null`) redirects nowhere new: `/login` reports an unreachable instance.
    const needsSetup = await readNeedsSetup()
    if (needsSetup === true)
      return to.path === '/setup' ? undefined : navigateTo('/setup')
    if (to.path === '/setup')
      return needsSetup === false ? navigateTo('/login') : undefined
    if (to.path === '/login')
      return
    return navigateTo({
      path: '/login',
      query: { redirect: to.fullPath },
    })
  }

  if (to.path === '/login')
    return
  if (to.path === '/setup')
    return navigateTo('/')
  if (user.value.role !== 'admin') {
    return navigateTo('/login?error=admin')
  }
})
