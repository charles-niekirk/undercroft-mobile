package live.undercroft.app.report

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
import live.undercroft.app.search.ReportKey
import live.undercroft.core.error.UiError
import live.undercroft.core.saved.ReportSaver
import live.undercroft.core.saved.SaveResult
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * "Save and share" for the report of [key]: saves it (`POST /v1/reports`), then offers the
 * share sheet. It is scoped to the report's nav entry, like [ReportViewModel].
 *
 * A save is one request, started by the user. A `Retry-After` countdown ticks against
 * [clock], the clock that dated it, and Retry stays disabled until it ends. There are no
 * automatic retries. Once saved, sharing again makes no new request.
 */
@AssistedInject
class SaveReportViewModel(
    @Assisted private val key: ReportKey,
    private val saver: ReportSaver,
    private val tabRouter: TabRouter,
    private val clock: Clock,
) : ViewModel() {
    private val _state = MutableStateFlow<SaveUiState>(SaveUiState.Idle)
    val state: StateFlow<SaveUiState> = _state.asStateFlow()

    private var saving: Job? = null
    private var countdown: Job? = null

    /**
     * Saves the report, and opens the share sheet when it is saved. Once saved, it opens the
     * sheet again without another request. Does nothing while saving, or while a countdown runs.
     */
    fun saveAndShare() {
        when (val current = _state.value) {
            SaveUiState.Idle -> save()
            SaveUiState.Saving -> Unit
            is SaveUiState.Saved -> _state.value = current.copy(sharePending = true)
            is SaveUiState.Failed -> if (current.canRetry) save()
        }
    }

    /** The screen opened the share sheet: it is not pending any more. */
    fun shareOpened() {
        _state.update { if (it is SaveUiState.Saved) it.copy(sharePending = false) else it }
    }

    /** Opens the Settings tab, to add or fix the API key. */
    fun openSettings() {
        tabRouter.select(AppTab.SETTINGS)
    }

    private fun save() {
        countdown?.cancel()
        _state.value = SaveUiState.Saving
        saving =
            viewModelScope.launch {
                when (val result = saver.save(key.postcode, key.uprn)) {
                    is SaveResult.Saved -> _state.value = SaveUiState.Saved(result.report, sharePending = true)
                    is SaveResult.Failed -> fail(result.error)
                }
            }
    }

    private fun fail(error: UiError) {
        val retryAt = (error as? UiError.TryLater)?.retryAt
        _state.value = SaveUiState.Failed(error, retryAt?.let(::secondsUntil))
        if (retryAt != null) countdown = viewModelScope.launch { countDown(retryAt) }
    }

    private suspend fun countDown(retryAt: Instant) {
        while (true) {
            val seconds = secondsUntil(retryAt)
            _state.update { if (it is SaveUiState.Failed) it.copy(retryInSeconds = seconds) else it }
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

    /** Creates the ViewModel for one [ReportKey]; screens use `assistedMetroViewModel`. */
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(key: ReportKey): SaveReportViewModel
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
    }
}
