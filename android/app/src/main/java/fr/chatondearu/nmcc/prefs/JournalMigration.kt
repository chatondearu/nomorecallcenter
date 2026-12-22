package fr.chatondearu.nmcc.prefs

import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first

/** Moves [key] out of the backed-up preferences into the journal store. */
class JournalMigration(
    private val old: DataStore<Preferences>,
    private val key: Preferences.Key<String>,
) : DataMigration<Preferences> {
    override suspend fun shouldMigrate(currentData: Preferences) = old.data.first()[key] != null

    override suspend fun migrate(currentData: Preferences): Preferences {
        val moved = old.data.first()[key] ?: return currentData
        return currentData.toMutablePreferences().apply { this[key] = moved }.toPreferences()
    }

    override suspend fun cleanUp() {
        old.edit { it.remove(key) }
    }
}
