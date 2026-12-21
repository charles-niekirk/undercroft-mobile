package live.undercroft.app.address

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import live.undercroft.app.navigation.AppTab
import live.undercroft.app.navigation.TabRouter
import live.undercroft.app.search.AddressPickerKey
import live.undercroft.core.address.AddressLookup
import live.undercroft.core.address.AddressRepository
import live.undercroft.core.error.UiError
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * One address picker: fetches the addresses for [key]'s postcode as soon as it is created.
 *
 * The addresses are kept here, in memory, and nowhere else (rule 8): the nav key holds only
 * the postcode, so a restored entry fetches them again. Popping the screen clears this and
 * cancels the request. A refused or missing API key sends the user to Settings. A
 * `Retry-After` counts down against [clock], the clock that dated it. There are no automatic
 * retries.
 */
@AssistedInject
class AddressPickerViewModel(
    @Assisted private val key: AddressPickerKey,
    private val addresses: AddressRepository,
    private val tabRouter: TabRouter,
    private val clock: Clock,
) : ViewModel() {
    private val _state = MutableStateFlow(AddressPickerUiState(key.postcode, AddressContent.Loading))
    val state: StateFlow<AddressPickerUiState> = _state.asStateFlow()

    private var request: Job? = null
    private var countdown: Job? = null

    init {
        load()
    }

    /** Asks again, if the failure allows it and any countdown has ended. */
    fun retry() {
        val failed = _state.value.content as? AddressContent.Failed ?: return
        if (failed.canRetry) load()
    }

    /** Opens the Settings tab, to add or fix the API key. */
    fun openSettings() {
        tabRouter.select(AppTab.SETTINGS)
    }

    private fun load() {
        request?.cancel()
        countdown?.cancel()
        setContent(AddressContent.Loading)
        request =
            viewModelScope.launch {
                when (val lookup = addresses.addresses(key.postcode)) {
                    is AddressLookup.Found -> setContent(AddressContent.Loaded(lookup.list))
                    is AddressLookup.Failed -> fail(lookup.error)
                }
            }
    }

    private fun fail(error: UiError) {
        val retryAt = (error as? UiError.TryLater)?.retryAt
        setContent(AddressContent.Failed(error, retryAt?.let(::secondsUntil)))
        if (retryAt != null) countdown = viewModelScope.launch { countDown(retryAt) }
        if (error.action == UiError.Action.OPEN_SETTINGS) openSettings()
    }

    private suspend fun countDown(retryAt: Instant) {
        while (true) {
            val seconds = secondsUntil(retryAt)
            _state.update { state ->
                val failed = state.content as? AddressContent.Failed ?: return@update state
                state.copy(content = failed.copy(retryInSeconds = seconds))
            }
            if (seconds == null) return
            // Wake when the shown number next changes.
            delay(retryAt - clock.now() - (seconds - 1).seconds)
        }
    }

    /** Whole seconds until [instant], rounded up, or `null` once it has passed. */
    private fun secondsUntil(instant: Instant): Long? {
        val left = instant - clock.now()
        if (left <= Duration.ZERO) return null
        return (left.inWholeMilliseconds + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND
    }

    private fun setContent(content: AddressContent) {
        _state.update { it.copy(content = content) }
    }

    /** Creates the ViewModel for one [AddressPickerKey]; screens use `assistedMetroViewModel`. */
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(key: AddressPickerKey): AddressPickerViewModel
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
    }
}
