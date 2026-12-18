package live.undercroft.app.settings

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import live.undercroft.core.client.ClientProvider
import live.undercroft.core.client.ClientState
import live.undercroft.core.client.KeyCheckResult
import live.undercroft.core.client.checkKey
import live.undercroft.core.settings.ApiKey
import live.undercroft.core.settings.BaseUrlCheck
import live.undercroft.core.settings.BaseUrlPolicy
import live.undercroft.core.settings.BaseUrlProblem
import live.undercroft.core.settings.PlatformServices
import live.undercroft.core.settings.SettingsStore

/**
 * The Settings screen: the API key (entered, checked, removed) and the API's base URL.
 *
 * The key field's text lives in [keyField], in this ViewModel's memory only: never in
 * `SavedStateHandle` or `rememberSaveable`, so an unsaved key is never written anywhere.
 */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class SettingsViewModel(
    private val clients: ClientProvider,
    private val settings: SettingsStore,
    platform: PlatformServices,
) : ViewModel() {
    private val policy: BaseUrlPolicy = platform.baseUrlPolicy
    private val form = MutableStateFlow(Form())

    /**
     * The key field. The screen edits it directly; this ViewModel writes to it only to
     * prefill it and to clear it once the key is saved, so the two never edit at once.
     */
    val keyField = TextFieldState()

    /** The base URL field. Filled with the saved URL once it's read, and again after a save or reset. */
    val baseUrlField = TextFieldState()

    val state: StateFlow<SettingsUiState> =
        combine(clients.state, settings.baseUrl, form) { client, baseUrl, form ->
            SettingsUiState(
                savedKey =
                    when (client) {
                        ClientState.Loading -> SavedKey.Loading
                        is ClientState.NoKey -> SavedKey.None
                        is ClientState.Ready -> SavedKey.Saved(client.apiKey.masked)
                    },
                keyInputError = form.keyInputError,
                keyCheck = form.keyCheck,
                baseUrl = baseUrl,
                baseUrlError = form.baseUrlError,
                cleartextHosts = policy.cleartextHosts.sorted(),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), SettingsUiState())

    init {
        viewModelScope.launch {
            val saved = settings.baseUrl.first()
            if (baseUrlField.text.isEmpty()) baseUrlField.setTextAndPlaceCursorAtEnd(saved)
        }
        // A debug build may prefill the field from local.properties, if no key is saved yet.
        val debugKey = platform.debugApiKey
        if (debugKey != null) {
            viewModelScope.launch {
                val first = clients.state.first { it != ClientState.Loading }
                if (first is ClientState.NoKey) {
                    if (keyField.text.isEmpty()) keyField.setTextAndPlaceCursorAtEnd(debugKey.value)
                }
            }
        }
    }

    /** The user edited [keyField]: an earlier format error no longer applies. */
    fun onKeyEdited() {
        form.update { it.copy(keyInputError = null) }
    }

    fun saveKey() {
        val key = ApiKey.parse(keyField.text.toString())
        if (key == null) {
            form.update { it.copy(keyInputError = KeyInputError.INVALID_FORMAT) }
            return
        }
        viewModelScope.launch {
            try {
                clients.saveKey(key)
                keyField.clearText()
                form.update { it.copy(keyInputError = null, keyCheck = KeyCheck.Idle) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                form.update { it.copy(keyInputError = KeyInputError.SAVE_FAILED) }
            }
        }
    }

    fun removeKey() {
        viewModelScope.launch {
            try {
                clients.removeKey()
            } finally {
                form.update { it.copy(keyCheck = KeyCheck.Idle) }
            }
        }
    }

    fun checkKey() {
        if (form.value.keyCheck == KeyCheck.Checking) return
        form.update { it.copy(keyCheck = KeyCheck.Checking) }
        viewModelScope.launch {
            val result = clients.checkKey()
            form.update { it.copy(keyCheck = KeyCheck.Done(result)) }
        }
    }

    /** The user edited [baseUrlField]: an earlier error no longer applies. */
    fun onBaseUrlEdited() {
        form.update { it.copy(baseUrlError = null) }
    }

    fun saveBaseUrl() {
        when (val check = policy.check(baseUrlField.text.toString())) {
            is BaseUrlCheck.Invalid -> {
                form.update { it.copy(baseUrlError = check.problem) }
            }

            is BaseUrlCheck.Valid -> {
                viewModelScope.launch {
                    settings.setBaseUrl(check.url)
                    baseUrlField.setTextAndPlaceCursorAtEnd(check.url)
                    form.update { it.copy(baseUrlError = null, keyCheck = KeyCheck.Idle) }
                }
            }
        }
    }

    fun resetBaseUrl() {
        viewModelScope.launch {
            settings.resetBaseUrl()
            baseUrlField.setTextAndPlaceCursorAtEnd(BaseUrlPolicy.DEFAULT_BASE_URL)
            form.update { it.copy(baseUrlError = null, keyCheck = KeyCheck.Idle) }
        }
    }

    /** The screen's state that isn't stored anywhere. */
    private data class Form(
        val keyInputError: KeyInputError? = null,
        val keyCheck: KeyCheck = KeyCheck.Idle,
        val baseUrlError: BaseUrlProblem? = null,
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

data class SettingsUiState(
    val savedKey: SavedKey = SavedKey.Loading,
    val keyInputError: KeyInputError? = null,
    val keyCheck: KeyCheck = KeyCheck.Idle,
    /** The saved base URL, or `null` while it's being read. */
    val baseUrl: String? = null,
    val baseUrlError: BaseUrlProblem? = null,
    /** Hosts this build may reach over plain HTTP: none in a release build. */
    val cleartextHosts: List<String> = emptyList(),
) {
    val baseUrlIsDefault: Boolean get() = baseUrl == BaseUrlPolicy.DEFAULT_BASE_URL
}

sealed interface SavedKey {
    data object Loading : SavedKey

    data object None : SavedKey

    /** [masked] shows the key's public id and hides its secret. */
    data class Saved(
        val masked: String,
    ) : SavedKey
}

sealed interface KeyCheck {
    data object Idle : KeyCheck

    data object Checking : KeyCheck

    data class Done(
        val result: KeyCheckResult,
    ) : KeyCheck
}

enum class KeyInputError {
    /** Not `uc_live_<12 hex>_<64 hex>`. */
    INVALID_FORMAT,

    /** The secure store refused it. */
    SAVE_FAILED,
}
