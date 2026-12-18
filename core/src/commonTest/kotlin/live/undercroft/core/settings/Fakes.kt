package live.undercroft.core.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** A [SecretStore] in memory, for tests. */
class InMemorySecretStore(
    var secret: String? = null,
) : SecretStore {
    override suspend fun read(): String? = secret

    override suspend fun write(secret: String) {
        this.secret = secret
    }

    override suspend fun clear() {
        secret = null
    }
}

/** A [SettingsStore] in memory, for tests. */
class FakeSettingsStore(
    initial: String = BaseUrlPolicy.DEFAULT_BASE_URL,
) : SettingsStore {
    override val baseUrl = MutableStateFlow(initial)

    override suspend fun setBaseUrl(url: String) {
        baseUrl.value = url
    }

    override suspend fun resetBaseUrl() {
        baseUrl.value = BaseUrlPolicy.DEFAULT_BASE_URL
    }
}

/** A Preferences [DataStore] in memory, for testing what sits on top of one. */
class InMemoryPreferencesDataStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())
    private val lock = Mutex()

    override val data: Flow<Preferences> = state

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        lock.withLock { transform(state.value).also { state.value = it } }
}
