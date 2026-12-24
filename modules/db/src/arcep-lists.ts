/**
 * The ARCEP lists (ADR-016): `data/arcep-lists.json` feeds both the server seed and the Android
 * bundle. Edit the file, then run `pnpm lists:bundle`.
 */
import { readFileSync } from 'node:fs'

export interface ArcepList {
  slug: string
  /** The app tells bundled entries from server ones by this id prefix. */
  bundleIdPrefix: string
  name: string
  licence: string
  attribution: string
  sourceUrl: string
  sourceDate: string
  /** National spelling (`0…`): the matcher maps it to `33…`. */
  prefixes: string[]
}

export interface ArcepLists {
  /** Phones replace their bundled list only for a higher revision: bump it with any change. */
  bundleRevision: number
  lists: ArcepList[]
}

export const ARCEP_SOURCE_ID = 'arcep-numbering-plan'

export const ANDROID_BUNDLE_URL = new URL('../../../android/app/src/main/assets/default_list.json', import.meta.url)

export function loadArcepLists(): ArcepLists {
  return JSON.parse(readFileSync(new URL('../data/arcep-lists.json', import.meta.url), 'utf8')) as ArcepLists
}

/** Content of the Android asset. */
export function renderAndroidBundle({ bundleRevision, lists }: ArcepLists): string {
  const bundle = {
    revision: bundleRevision,
    attribution: [...new Set(lists.map(list => `${list.name}: ${list.attribution} (${list.sourceDate}, ${list.licence})`))].join(' | '),
    entries: lists.flatMap(list => list.prefixes.map(pattern => ({
      id: `${list.bundleIdPrefix}-${pattern}`,
      list: list.slug,
      pattern,
      active: true,
      revision: bundleRevision,
    }))),
  }
  return `${JSON.stringify(bundle, null, 2)}\n`
}
