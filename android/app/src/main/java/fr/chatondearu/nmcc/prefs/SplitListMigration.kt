package fr.chatondearu.nmcc.prefs

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import org.json.JSONArray

internal val keyBundleRevision = longPreferencesKey("bundle_list_revision")
internal val keyBundleJson = stringPreferencesKey("bundle_list_json")
internal val keyServerRevision = longPreferencesKey("server_list_revision")
internal val keyServerJson = stringPreferencesKey("server_list_json")
internal val keyServerManaged = stringSetPreferencesKey("server_list_managed")

/** Ids the bundled asset uses; the server's are UUIDs. */
private val bundleIdPrefixes = listOf("npv-", "sva-")

/**
 * Splits the single snapshot written before #132. Neither half gets a revision: the bundle is
 * replaced by the asset (keeping what was switched off) and the server list is fetched in full.
 * Both keep blocking until then.
 */
internal object SplitListMigration : DataMigration<Preferences> {
    private val oldRevision = longPreferencesKey("list_revision")
    private val oldJson = stringPreferencesKey("list_entries_json")

    override suspend fun shouldMigrate(currentData: Preferences): Boolean = oldJson in currentData

    override suspend fun migrate(currentData: Preferences): Preferences {
        val old = JSONArray(currentData[oldJson] ?: "[]")
        val (bundle, server) = List(old.length()) { old.getJSONObject(it) }
            .partition { entry -> bundleIdPrefixes.any { entry.getString("id").startsWith(it) } }
        return currentData.toMutablePreferences().apply {
            this[keyBundleJson] = JSONArray(bundle).toString()
            this[keyServerJson] = JSONArray(server).toString()
            remove(oldJson)
            remove(oldRevision)
        }
    }

    override suspend fun cleanUp() = Unit
}
