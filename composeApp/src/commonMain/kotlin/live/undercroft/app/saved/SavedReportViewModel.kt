package live.undercroft.app.saved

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
import live.undercroft.app.report.ReportContent
import live.undercroft.app.report.ReportUiState
import live.undercroft.core.error.UiError
import live.undercroft.core.report.SavedReportRepository
import live.undercroft.core.report.SavedReportState
import live.undercroft.designsystem.attribution.LogoLoader
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** What the saved report screen shows. */
sealed interface SavedReportUiState {
    /** The request is in flight. */
    data object Opening : SavedReportUiState

    /**
     * The report, whole, as it was saved. [report] is the same state the live report screen
     * draws, so the two look alike. It is held in memory only.
     */
    data class Loaded(
        val savedAt: Instant,
        val expiresAt: Instant,
        val report: ReportUiState,
    ) : SavedReportUiState

    /**
     * It could not be opened. [retryInSeconds] is whole seconds left of a `Retry-After`
     * countdown, or `null` when there is none, or it has ended.
     */
    data class Failed(
        val error: UiError,
        val retryInSeconds: Long? = null,
    ) : SavedReportUiState {
        /** Retry is offered for these errors, and enabled once any countdown ends. */
        val retryOffered: Boolean
            get() = error.action == UiError.Action.RETRY || error.action == UiError.Action.OPEN_SETTINGS

        val canRetry: Boolean get() = retryOffered && retryInSeconds == null
    }
}

/**
 * One saved report screen: fetches the report for [key] as soon as it is created, once. It is
 * scoped to its nav entry, so popping the screen clears it, which cancels the request.
 *
 * A refused or missing API key sends the user to Settings. A `Retry-After` countdown ticks
 * against [clock], the clock that dated it, and Retry stays disabled until it ends. The report
 * is never written anywhere: it lives in [state] until the screen is popped.
 */
@AssistedInject
class SavedReportViewModel(
    @Assisted private val key: SavedReportKey,
    private val reports: SavedReportRepository,
    private val tabRouter: TabRouter,
    private val clock: Clock,
    /** Draws the Ofcom logo in the attribution footer. */
    val logoLoader: LogoLoader,
) : ViewModel() {
    private val _state = MutableStateFlow<SavedReportUiState>(SavedReportUiState.Opening)
    val state: StateFlow<SavedReportUiState> = _state.asStateFlow()

    private val _report = MutableStateFlow(NO_REPORT)

    /**
     * The opened report, for card detail above this screen to read from. Without cards until
     * the report is loaded.
     */
    val report: StateFlow<ReportUiState> = _report.asStateFlow()

    private var request: Job? = null
    private var countdown: Job? = null

    init {
        open()
    }

    /** Asks again, if the failure allows it and any countdown has ended. */
    fun retry() {
        val failed = _state.value as? SavedReportUiState.Failed ?: return
        if (failed.canRetry) open()
    }

    /** Opens the Settings tab, to add or fix the API key. */
    fun openSettings() {
        tabRouter.select(AppTab.SETTINGS)
    }

    private fun open() {
        request?.cancel()
        countdown?.cancel()
        _state.value = SavedReportUiState.Opening
        _report.value = NO_REPORT
        request =
            viewModelScope.launch {
                when (val result = reports.open(key.id)) {
                    is SavedReportState.Loaded -> {
                        val report =
                            ReportUiState(
                                postcode = result.summary.query.postcode,
                                uprn = result.summary.query.uprn,
                                content = ReportContent.Complete(result.summary, result.cards),
                            )
                        _report.value = report
                        _state.value = SavedReportUiState.Loaded(result.savedAt, result.expiresAt, report)
                    }

                    is SavedReportState.Failed -> {
                        fail(result.error)
                    }
                }
            }
    }

    private fun fail(error: UiError) {
        val retryAt = (error as? UiError.TryLater)?.retryAt
        _state.value = SavedReportUiState.Failed(error, retryAt?.let(::secondsUntil))
        if (retryAt != null) countdown = viewModelScope.launch { countDown(retryAt) }
        if (error.action == UiError.Action.OPEN_SETTINGS) openSettings()
    }

    private suspend fun countDown(retryAt: Instant) {
        while (true) {
            val seconds = secondsUntil(retryAt)
            _state.update { state ->
                (state as? SavedReportUiState.Failed)?.copy(retryInSeconds = seconds) ?: state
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

    /** Creates the ViewModel for one [SavedReportKey]; screens use `assistedMetroViewModel`. */
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(key: SavedReportKey): SavedReportViewModel
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L

        /** What card detail sees before the report has loaded: no cards. */
        val NO_REPORT = ReportUiState(postcode = "", uprn = null, content = ReportContent.InProgress(emptyList()))
    }
}
