package fr.chatondearu.nmcc.store

import android.content.Context
import fr.chatondearu.nmcc.prefs.AppPrefs
import org.json.JSONObject

/**
 * Seeds / upgrades the bundled list from assets so screening works without a backend.
 * Replaces the bundled snapshot when the asset revision is newer; the server's is left alone.
 */
object OfflineBootstrap {
    private const val ASSET = "default_list.json"

    suspend fun ensureBundledList(context: Context, prefs: AppPrefs) {
        val raw = context.assets.open(ASSET).bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val revision = root.optLong("revision", 1L)
        if (prefs.getBundleList().revision >= revision) return

        LocalRuleStore(prefs).applyBundle(revision, root.getJSONArray("entries").toString())
    }
}
