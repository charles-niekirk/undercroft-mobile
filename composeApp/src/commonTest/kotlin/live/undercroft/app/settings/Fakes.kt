package live.undercroft.app.settings

import kotlinx.coroutines.flow.MutableStateFlow
import live.undercroft.core.settings.BaseUrlPolicy
import live.undercroft.core.settings.SecretStore
import live.undercroft.core.settings.SettingsStore

/** Fictional keys, in the API's format. */
internal object TestKeys {
    const val KEY = "uc_live_000000000000_0000000000000000000000000000000000000000000000000000000000000000"
    const val OTHER = "uc_live_0123456789ab_ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff"
}

internal class InMemorySecretStore(
    var secret: String? = null,
    private val failWrites: Boolean = false,
) : SecretStore {
    override suspend fun read(): String? = secret

    override suspend fun write(secret: String) {
        check(!failWrites) { "refused" }
        this.secret = secret
    }

    override suspend fun clear() {
        secret = null
    }
}

internal class FakeSettingsStore(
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
