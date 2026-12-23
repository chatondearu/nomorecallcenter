/** What `/setup` does with a refused first sign-up. The server text is never shown. */
export interface SetupFailure {
  /** `already`: the instance got its first account meanwhile. */
  on: 'email' | 'password' | 'unreachable' | 'form' | 'already'
  message: string
}

interface FetchFailure {
  status?: number
  data?: { code?: string, message?: string }
}

// The hooks of modules/app/server/lib/auth.ts send a message and no code.
const RESERVED = 'Only the bootstrap admin email may register on an empty instance'

export const PASSWORD_TOO_SHORT = 'Le mot de passe doit contenir 8 caractères au minimum.'
const UNREACHABLE = 'Impossible de joindre l’instance. Vérifiez que le serveur est démarré, puis réessayez.'

/** `needsSetup` is read again after the refusal; `null` when that read failed. */
export function setupFailure(error: unknown, needsSetup: boolean | null): SetupFailure {
  const { status, data } = (error ?? {}) as FetchFailure

  // No status: the request never got an answer. 502 to 504: a proxy answered for the instance.
  if (!status || (status >= 502 && status <= 504))
    return { on: 'unreachable', message: UNREACHABLE }
  if (needsSetup === false)
    return { on: 'already', message: '' }
  // Rate limited: no wording that invites an immediate retry.
  if (status === 429)
    return { on: 'form', message: 'Trop de tentatives. Patientez une minute avant de recommencer.' }
  if (data?.message === RESERVED) {
    return {
      on: 'email',
      message: 'Cette instance est réservée à une autre adresse. Utilisez celle prévue par la personne qui l’a installée.',
    }
  }
  if (data?.code === 'PASSWORD_TOO_SHORT')
    return { on: 'password', message: PASSWORD_TOO_SHORT }
  if (data?.code === 'INVALID_EMAIL')
    return { on: 'email', message: 'Saisissez une adresse e-mail valide.' }
  // On an empty instance, any other 403 is the origin check.
  if (status === 403)
    return { on: 'form', message: 'Création refusée par le serveur. Vérifiez l’adresse de l’administration, puis réessayez.' }
  return { on: 'form', message: 'Le compte n’a pas pu être créé. Réessayez.' }
}
