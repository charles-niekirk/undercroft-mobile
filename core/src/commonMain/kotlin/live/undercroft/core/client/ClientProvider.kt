package live.undercroft.core.client

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import live.undercroft.core.settings.ApiKey
import live.undercroft.core.settings.SecretStore
import live.undercroft.core.settings.SettingsStore
import undercroft.client.UndercroftClient

/**
 * Holds the app's one [UndercroftClient], for the saved API key and base URL.
 *
 * When either changes it builds a new client, publishes it in [state], and then closes the
 * old one. A call still running on the old client fails, as it should: it was made with
 * settings the user has since changed.
 *
 * The client is built with no Ktor `Logging` (request headers hold the key) and no
 * `HttpCache` (report bodies must never be cached).
 *
 * @param scope Where the stored key is loaded and the settings are watched: the app's scope.
 * @param createClient Builds a client. Tests pass one over a `MockEngine`.
 */
class ClientProvider(
    private val secrets: SecretStore,
    settings: SettingsStore,
    scope: CoroutineScope,
    private val createClient: (baseUrl: String, apiKey: ApiKey) -> UndercroftClient = ::defaultClient,
) {
    private val storedKey = MutableStateFlow<StoredKey>(StoredKey.Loading)
    private val keyLock = Mutex()
    private val _state = MutableStateFlow<ClientState>(ClientState.Loading)
    private var current: UndercroftClient? = null
    private val watcher: Job

    /** The client to use, or why there is none. */
    val state: StateFlow<ClientState> = _state.asStateFlow()

    init {
        scope.launch {
            keyLock.withLock {
                if (storedKey.value != StoredKey.Loading) return@withLock
                // An unreadable or malformed entry is treated as no key: the user enters it again.
                val stored = runCatching { secrets.read() }.getOrNull()?.let(ApiKey::parse)
                storedKey.value = stored?.let(StoredKey::Present) ?: StoredKey.None
            }
        }
        watcher =
            scope.launch {
                combine(storedKey, settings.baseUrl, ::Pair)
                    .distinctUntilChanged()
                    .collect { (key, baseUrl) -> publish(key, baseUrl) }
            }
    }

    /** Saves [apiKey] in the [SecretStore] and builds a client with it. */
    suspend fun saveKey(apiKey: ApiKey) {
        keyLock.withLock {
            secrets.write(apiKey.value)
            storedKey.value = StoredKey.Present(apiKey)
        }
    }

    /** Removes the saved key, and closes the client that used it. */
    suspend fun removeKey() {
        keyLock.withLock {
            secrets.clear()
            storedKey.value = StoredKey.None
        }
    }

    /** Stops watching the settings and closes the current client. */
    fun close() {
        watcher.cancel()
        current?.close()
        current = null
    }

    private fun publish(
        key: StoredKey,
        baseUrl: String,
    ) {
        val old = current
        val next =
            when (key) {
                StoredKey.Loading -> ClientState.Loading
                StoredKey.None -> ClientState.NoKey(baseUrl)
                is StoredKey.Present -> ClientState.Ready(baseUrl, key.apiKey, createClient(baseUrl, key.apiKey))
            }
        current = (next as? ClientState.Ready)?.client
        _state.value = next
        old?.close()
    }

    private sealed interface StoredKey {
        data object Loading : StoredKey

        data object None : StoredKey

        data class Present(
            val apiKey: ApiKey,
        ) : StoredKey
    }
}

/** The SDK's client, with the platform's default engine and nothing else installed. */
private fun defaultClient(
    baseUrl: String,
    apiKey: ApiKey,
): UndercroftClient = UndercroftClient(baseUrl, apiKey.value)

/** What [ClientProvider] has to offer. */
sealed interface ClientState {
    /** The saved key and settings are still being read. Not the same as [NoKey]. */
    data object Loading : ClientState

    /** No API key is saved. Requests can't be made until one is. */
    data class NoKey(
        val baseUrl: String,
    ) : ClientState

    /** A client for [baseUrl] with [apiKey]. Use it, but don't close it: the provider does. */
    class Ready internal constructor(
        val baseUrl: String,
        val apiKey: ApiKey,
        val client: UndercroftClient,
    ) : ClientState {
        // [ApiKey.toString] hides the secret; the client's own toString holds nothing.
        override fun toString(): String = "Ready(baseUrl=$baseUrl, apiKey=$apiKey)"
    }
}
