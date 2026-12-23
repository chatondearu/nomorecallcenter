package fr.chatondearu.nmcc.prefs

import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first

/** Deletes [key] and its value. */
class DropKeyMigration(private val key: Preferences.Key<String>) : DataMigration<Preferences> {
    override suspend fun shouldMigrate(currentData: Preferences) = currentData[key] != null

    override suspend fun migrate(currentData: Preferences): Preferences =
        currentData.toMutablePreferences().apply { remove(key) }.toPreferences()

    override suspend fun cleanUp() = Unit
}

/** Moves [keys] out of the backed-up preferences into the no-backup store. */
class JournalMigration(
    private val old: DataStore<Preferences>,
    private vararg val keys: Preferences.Key<String>,
) : DataMigration<Preferences> {
    override suspend fun shouldMigrate(currentData: Preferences) =
        old.data.first().let { data -> keys.any { data[it] != null } }

    override suspend fun migrate(currentData: Preferences): Preferences {
        val data = old.data.first()
        val moved = currentData.toMutablePreferences()
        keys.forEach { key -> data[key]?.let { moved[key] = it } }
        return moved.toPreferences()
    }

    override suspend fun cleanUp() {
        old.edit { data -> keys.forEach { data.remove(it) } }
    }
}
