import { publicInstanceUrl } from '../utils/instance-url'

/** Read on the server at run time, then carried to the client in the payload. */
export function useInstanceUrl() {
  const requestOrigin = useRequestURL().origin
  return useState('instance-url', () =>
    publicInstanceUrl(import.meta.server ? process.env.BETTER_AUTH_URL : undefined, requestOrigin))
}
