package fr.chatondearu.nmcc.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import fr.chatondearu.nmcc.store.JournalEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.File

/** Backed up by Android: no caller number from a call goes here. Internal for the test of that. */
internal val Context.dataStore by preferencesDataStore(
    name = "nmcc_prefs",
    produceMigrations = { listOf(SplitListMigration) },
)

/**
 * One stored block list: its entries, and the revision of whoever wrote them (0: none yet).
 * [managedLists] is set on the server's only: the named lists it replaces in the bundle (ADR-016).
 */
data class ListSnapshot(val revision: Long, val json: String, val managedLists: Set<String> = emptySet())

private val keyJournal = stringPreferencesKey("blocked_journal_json")
/**
 * Queues written before #107 may hold dialled numbers, and no item records a direction:
 * that key is dropped unsent.
 */
private val keyUndirectedQueue = stringPreferencesKey("event_queue_json")
/** Up to 0.4.0 the queue also took calls screened before sign-in, without consent: dropped unsent. */
private val keyUnconsentedQueue = stringPreferencesKey("incoming_event_queue_json")
private val keyEventQueue = stringPreferencesKey("consented_event_queue_json")
/** Server URL the user accepted the disclosure for. Per phone, so not in the backed-up store. */
private val keyConsentUrl = stringPreferencesKey("consent_server_url")
private val keyLastScreen = stringPreferencesKey("last_screen_json")
private var journalStore: DataStore<Preferences>? = null

/**
 * The journal, the event queue and the last screened call hold caller numbers, contacts included:
 * they live in `noBackupFilesDir`, which Android leaves out of cloud backups and device transfers.
 * One instance per process.
 */
@Synchronized
private fun journalStoreOf(context: Context): DataStore<Preferences> =
    journalStore ?: PreferenceDataStoreFactory.create(
        migrations = journalMigrations(context.dataStore),
        produceFile = { File(context.noBackupFilesDir, "journal.preferences_pb") },
    ).also { journalStore = it }

internal fun journalMigrations(backedUp: DataStore<Preferences>) = listOf(
    JournalMigration(backedUp, keyJournal, keyUndirectedQueue, keyLastScreen),
    DropKeyMigration(keyUndirectedQueue),
    DropKeyMigration(keyUnconsentedQueue),
)

class AppPrefs(private val context: Context) {
    private val keyBaseUrl = stringPreferencesKey("base_url")
    private val keyEmail = stringPreferencesKey("email")
    private val keyRulesJson = stringPreferencesKey("personal_rules_json")
    private val keyContactsOnly = booleanPreferencesKey("contacts_only")
    private val keyBlockHidden = booleanPreferencesKey("block_hidden_numbers")
    private val keyNotifyBlocked = booleanPreferencesKey("notify_blocked")
    private val journal get() = journalStoreOf(context.applicationContext)
    private val keySmsFilter = booleanPreferencesKey("sms_filter")
    private val keyFirstRunDone = booleanPreferencesKey("first_run_done")

    val baseUrl: Flow<String> = context.dataStore.data.map { it[keyBaseUrl] ?: "" }
    val email: Flow<String> = context.dataStore.data.map { it[keyEmail] ?: "" }
    val lastScreenJson: Flow<String> get() = journal.data.map { it[keyLastScreen] ?: "" }
    val contactsOnly: Flow<Boolean> = context.dataStore.data.map { it[keyContactsOnly] ?: false }
    val blockHiddenNumbers: Flow<Boolean> = context.dataStore.data.map { it[keyBlockHidden] ?: false }
    val notifyBlocked: Flow<Boolean> = context.dataStore.data.map { it[keyNotifyBlocked] ?: false }
    val blockedJournalJson: Flow<String> get() = journal.data.map { it[keyJournal] ?: "[]" }
    /** On by default: before the switch existed, granting the permission was enough. */
    val smsFilter: Flow<Boolean> = context.dataStore.data.map { it[keySmsFilter] ?: true }
    val firstRunDone: Flow<Boolean> = context.dataStore.data.map { it[keyFirstRunDone] ?: false }
    val rulesJson: Flow<String> = context.dataStore.data.map { it[keyRulesJson] ?: "[]" }
    /** Emits when either list changes. */
    val listJsons: Flow<List<String>> =
        context.dataStore.data.map {
            listOf(it[keyBundleJson] ?: "[]", it[keyServerJson] ?: "[]", it[keyServerManaged].orEmpty().sorted().joinToString())
        }

    suspend fun getBaseUrl(): String = baseUrl.first()
    suspend fun getEmail(): String = email.first()
    suspend fun getBundleList(): ListSnapshot =
        context.dataStore.data.first().snapshot(keyBundleRevision, keyBundleJson)

    suspend fun getServerList(): ListSnapshot =
        context.dataStore.data.first().serverSnapshot()

    private fun Preferences.snapshot(revision: Preferences.Key<Long>, json: Preferences.Key<String>) =
        ListSnapshot(this[revision] ?: 0L, this[json] ?: "[]")

    private fun Preferences.serverSnapshot() =
        snapshot(keyServerRevision, keyServerJson).copy(managedLists = this[keyServerManaged].orEmpty())

    suspend fun getRulesJson(): String =
        context.dataStore.data.first()[keyRulesJson] ?: "[]"

    suspend fun getEventQueueJson(): String =
        journal.data.first()[keyEventQueue] ?: "[]"

    suspend fun getLastScreenJson(): String = lastScreenJson.first()

    suspend fun getContactsOnly(): Boolean =
        context.dataStore.data.first()[keyContactsOnly] ?: false

    suspend fun getBlockHiddenNumbers(): Boolean =
        context.dataStore.data.first()[keyBlockHidden] ?: false

    suspend fun getNotifyBlocked(): Boolean =
        context.dataStore.data.first()[keyNotifyBlocked] ?: false

    suspend fun getBlockedJournalJson(): String =
        blockedJournalJson.first()

    /** Another instance has other entries and revisions: its predecessor's list goes with it. */
    suspend fun setBaseUrl(url: String) {
        val next = url.trim().trimEnd('/')
        context.dataStore.edit {
            if (next != (it[keyBaseUrl] ?: "")) {
                it.remove(keyServerRevision)
                it.remove(keyServerJson)
                it.remove(keyServerManaged)
            }
            it[keyBaseUrl] = next
        }
    }

    suspend fun setEmail(value: String) {
        context.dataStore.edit { it[keyEmail] = value.trim() }
    }

    suspend fun updateBundleList(transform: (ListSnapshot) -> ListSnapshot) {
        context.dataStore.edit {
            val next = transform(it.snapshot(keyBundleRevision, keyBundleJson))
            it[keyBundleRevision] = next.revision
            it[keyBundleJson] = next.json
        }
    }

    /** With [from], writes nothing when the instance is no longer the one that answered. */
    suspend fun updateServerList(from: String? = null, transform: (ListSnapshot) -> ListSnapshot) {
        context.dataStore.edit {
            if (from != null && from != it[keyBaseUrl]) return@edit
            val next = transform(it.serverSnapshot())
            it[keyServerRevision] = next.revision
            it[keyServerJson] = next.json
            it[keyServerManaged] = next.managedLists
        }
    }

    suspend fun setRulesJson(json: String) {
        context.dataStore.edit { it[keyRulesJson] = json }
    }

    suspend fun setEventQueueJson(json: String) {
        journal.edit { it[keyEventQueue] = json }
    }

    suspend fun getConsentUrl(): String = journal.data.first()[keyConsentUrl] ?: ""

    /** Events waiting for another server go with its consent: they are never sent to [url]. */
    suspend fun giveConsent(url: String) {
        journal.edit {
            if (it[keyConsentUrl] != url) it.remove(keyEventQueue)
            it[keyConsentUrl] = url
        }
    }

    /** The queue, when the user consented to [server]; null otherwise. */
    suspend fun eventQueueFor(server: String): String? {
        val data = journal.data.first()
        return if (data[keyConsentUrl] == server) data[keyEventQueue] ?: "[]" else null
    }

    /** Writes nothing without consent for [server], checked in the same transaction. */
    suspend fun updateEventQueue(server: String, transform: (String) -> String) {
        journal.edit {
            if (it[keyConsentUrl] == server) it[keyEventQueue] = transform(it[keyEventQueue] ?: "[]")
        }
    }

    suspend fun setLastScreenJson(json: String) {
        journal.edit { it[keyLastScreen] = json }
    }

    suspend fun setContactsOnly(enabled: Boolean) {
        context.dataStore.edit { it[keyContactsOnly] = enabled }
    }

    suspend fun setBlockHiddenNumbers(enabled: Boolean) {
        context.dataStore.edit { it[keyBlockHidden] = enabled }
    }

    suspend fun setNotifyBlocked(enabled: Boolean) {
        context.dataStore.edit { it[keyNotifyBlocked] = enabled }
    }

    /**
     * Local journal of screened calls. Contacts are never written here from the provider.
     * The stored key keeps its old name ("blocked") so earlier entries are still read.
     */
    suspend fun appendJournal(entry: JournalEntry) {
        journal.edit {
            val arr = org.json.JSONArray(it[keyJournal] ?: "[]")
            arr.put(
                org.json.JSONObject()
                    .put("number", entry.number)
                    .put("pattern", entry.pattern)
                    .put("at", entry.at)
                    .put("action", if (entry.blocked) "blocked" else "allowed")
                    .put("source", entry.source?.name),
            )
            while (arr.length() > 100) arr.remove(0)
            it[keyJournal] = arr.toString()
        }
    }

    suspend fun setSmsFilter(enabled: Boolean) {
        context.dataStore.edit { it[keySmsFilter] = enabled }
    }

    suspend fun setFirstRunDone() {
        context.dataStore.edit { it[keyFirstRunDone] = true }
    }

    /** Clears auth identity only — keeps bundled/local lists for offline screening. */
    suspend fun clearSessionLocal() {
        context.dataStore.edit { it.remove(keyEmail) }
        journal.edit {
            it.remove(keyEventQueue)
            it.remove(keyConsentUrl)
        }
    }
}
