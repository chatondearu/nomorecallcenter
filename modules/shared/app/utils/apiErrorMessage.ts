/**
 * French sentence for an API failure (X-04): what happened and what to do.
 * The server text is never shown; `useApi` logs it.
 */
export function apiErrorMessage(error: unknown): string {
  const failure = (error ?? {}) as {
    name?: string
    statusCode?: number
    status?: number
    response?: { status?: number }
  }
  const status = failure.statusCode ?? failure.status ?? failure.response?.status

  if (status === 401)
    return 'Votre session a expiré. Reconnectez-vous.'
  if (status === 403)
    return 'Accès refusé. Un compte administrateur est requis.'
  if (status === 404)
    return 'Élément introuvable. Actualisez la page, puis réessayez.'
  if (status === 409)
    return 'La situation a changé entre-temps. Actualisez la page, puis réessayez.'
  if (status === 400 || status === 422)
    return 'Demande refusée. Vérifiez les informations saisies, puis réessayez.'
  if (status === 429)
    return 'Trop de tentatives. Patientez un instant, puis réessayez.'
  if (status !== undefined && status >= 500)
    return 'Le serveur a rencontré une erreur. Réessayez dans un instant.'
  // `$fetch` raises a FetchError without status when no response came back.
  if (status === undefined && failure.name === 'FetchError')
    return 'Le serveur ne répond pas. Vérifiez votre connexion, puis réessayez.'
  return 'Une erreur est survenue. Réessayez.'
}
