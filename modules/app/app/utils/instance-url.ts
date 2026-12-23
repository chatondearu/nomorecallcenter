/** Public address of the instance: `BETTER_AUTH_URL` when set, else the origin of the request. */
export function publicInstanceUrl(configured: string | undefined, requestOrigin: string): string {
  return (configured || requestOrigin).replace(/\/+$/, '')
}
