/** What `/rejoindre` does with a refused sign-up. The server text is never shown. */
export type SignupFailure = { invalidInvite: true } | { invalidInvite: false, message: string }

interface FetchFailure {
  status?: number
  data?: { code?: string, message?: string }
}

// The invitation hooks of server/lib/auth.ts send a message and no code.
const INVITE_GONE = [
  'Invite not found, used, or expired',
  'Public sign-up is disabled. Use a valid invite token.',
]
const EMAIL_MISMATCH = 'Invite email does not match registration email'

function message(text: string): SignupFailure {
  return { invalidInvite: false, message: text }
}

export function signupFailure(error: unknown): SignupFailure {
  const { status, data } = (error ?? {}) as FetchFailure

  if (data?.message && INVITE_GONE.includes(data.message))
    return { invalidInvite: true }
  if (data?.message === EMAIL_MISMATCH)
    return message('Cette adresse e-mail ne correspond pas à l’invitation.')
  if (data?.code?.startsWith('USER_ALREADY_EXISTS'))
    return message('Un compte existe déjà avec cette adresse e-mail. Connectez-vous depuis l’application.')
  if (data?.code === 'PASSWORD_TOO_SHORT')
    return message('Le mot de passe doit contenir au moins 8 caractères.')
  // No status: the request never got an answer. 502 to 504: a proxy answered for the instance.
  if (!status || (status >= 502 && status <= 504))
    return message('L’instance est injoignable. Vérifiez votre connexion, puis réessayez.')
  return message('Le compte n’a pas pu être créé. Réessayez.')
}
