import { writeFileSync } from 'node:fs'
import { ANDROID_BUNDLE_URL, loadArcepLists, renderAndroidBundle } from './arcep-lists.js'

writeFileSync(ANDROID_BUNDLE_URL, renderAndroidBundle(loadArcepLists()))
console.log('[lists:bundle] wrote android/app/src/main/assets/default_list.json')
