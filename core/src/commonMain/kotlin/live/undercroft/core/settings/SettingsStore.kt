package live.undercroft.core.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import okio.Path.Companion.toPath

/** The app's settings, apart from the API key (which only the [SecretStore] holds). */
interface SettingsStore {
    /** The API's base URL: the saved one, or [BaseUrlPolicy.DEFAULT_BASE_URL]. */
    val baseUrl: Flow<String>

    /** Saves [url], which [BaseUrlPolicy.check] has already accepted and normalised. */
    suspend fun setBaseUrl(url: String)

    /** Goes back to [BaseUrlPolicy.DEFAULT_BASE_URL]. */
    suspend fun resetBaseUrl()
}

/** [SettingsStore] in a Preferences DataStore file. */
class DataStoreSettingsStore internal constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsStore {
    override val baseUrl: Flow<String> =
        dataStore.data
            .map { it[BASE_URL] ?: BaseUrlPolicy.DEFAULT_BASE_URL }
            .distinctUntilChanged()

    override suspend fun setBaseUrl(url: String) {
        dataStore.edit { it[BASE_URL] = url }
    }

    override suspend fun resetBaseUrl() {
        dataStore.edit { it.remove(BASE_URL) }
    }

    companion object {
        private val BASE_URL = stringPreferencesKey("base_url")

        /** The settings file's name, under the platform's `datastore/` directory. */
        const val FILE_NAME = "settings.preferences_pb"

        /**
         * A store in the file at [path]. Make one per file per process: DataStore refuses
         * two instances on one file.
         */
        fun create(path: String): DataStoreSettingsStore =
            DataStoreSettingsStore(PreferenceDataStoreFactory.createWithPath(produceFile = { path.toPath() }))
    }
}
