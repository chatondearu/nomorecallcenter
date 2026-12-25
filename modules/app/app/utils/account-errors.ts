/** French sentence for a refused action of `/compte`. The server text is never shown. */
export function accountFailure(error: unknown): string {
  const { status } = (error ?? {}) as { status?: number }

  // Better Auth and our request endpoint both answer 400 for a wrong password.
  if (status === 400)
    return 'Mot de passe incorrect.'
  if (status === 401)
    return 'Votre session a expiré. Reconnectez-vous.'
  // The instance changed its deletion mode since the page was read.
  if (status === 403 || status === 409)
    return 'La situation a changé entre-temps. Rechargez la page, puis réessayez.'
  if (status === 429)
    return 'Trop de tentatives. Patientez un instant, puis réessayez.'
  // No status: the request never got an answer. 502 to 504: a proxy answered for the instance.
  if (!status || (status >= 502 && status <= 504))
    return 'L’instance est injoignable. Vérifiez votre connexion, puis réessayez.'
  return 'Une erreur est survenue. Réessayez.'
}
