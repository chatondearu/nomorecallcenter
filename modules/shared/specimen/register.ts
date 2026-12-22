// The specimen page of the UI parity check (ADR-013). Not a product route: it exists only
// when `pnpm ui:parity:components` starts a dev server with NMCC_UI_PARITY=1.
import { fileURLToPath } from 'node:url'

export const SPECIMEN_PATH = '/__parity'

export function addSpecimenPage(
  pages: { name?: string, path: string, file?: string }[],
  env: Record<string, string | undefined>,
) {
  if (env.NMCC_UI_PARITY !== '1')
    return
  pages.push({
    name: 'ui-parity-specimen',
    path: SPECIMEN_PATH,
    file: fileURLToPath(new URL('./ParitySpecimen.vue', import.meta.url)),
  })
}
