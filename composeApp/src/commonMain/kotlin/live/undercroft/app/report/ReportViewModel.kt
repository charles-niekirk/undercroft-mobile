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
import live.undercroft.core.report.ReportRepository
import live.undercroft.core.report.ReportState
import live.undercroft.designsystem.attribution.LogoLoader
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * One report screen: streams the report for [key] as soon as it is created.
 *
 * It is scoped to its nav entry, so popping the screen clears it, which cancels the stream
 * and with it the HTTP request. A refused or missing API key sends the user to Settings. A
 * `Retry-After` countdown ticks against [clock], the clock that dated it, and Retry stays
 * disabled until it ends. There are no automatic retries.
 */
@AssistedInject
class ReportViewModel(
    @Assisted private val key: ReportKey,
    private val reports: ReportRepository,
    private val tabRouter: TabRouter,
    private val clock: Clock,
    /** Draws the Ofcom logo in the attribution footer. */
    val logoLoader: LogoLoader,
) : ViewModel() {
    private val _state = MutableStateFlow(ReportUiState(key.postcode, key.uprn, ReportContent.InProgress(emptyList())))
    val state: StateFlow<ReportUiState> = _state.asStateFlow()

    private var stream: Job? = null
    private var countdown: Job? = null

    init {
        start()
    }

    /** Asks again, if the failure allows it and any countdown has ended. */
    fun retry() {
        val failed = _state.value.content as? ReportContent.Failed ?: return
        if (failed.canRetry) start()
    }

    /** Opens the Settings tab, to add or fix the API key. */
    fun openSettings() {
        tabRouter.select(AppTab.SETTINGS)
    }

    private fun start() {
        stream?.cancel()
        countdown?.cancel()
        setContent(ReportContent.InProgress(emptyList()))
        stream =
            viewModelScope.launch {
                reports.stream(key.postcode, key.uprn).collect { report ->
                    when (report) {
                        is ReportState.Streaming -> setContent(ReportContent.InProgress(groupByCategory(report.cards)))
                        is ReportState.Complete -> setContent(ReportContent.Complete(report.summary, report.cards))
                        is ReportState.Failed -> fail(report.error)
                    }
                }
            }
    }

    private fun fail(error: UiError) {
        val retryAt = (error as? UiError.TryLater)?.retryAt
        setContent(ReportContent.Failed(error, retryAt?.let(::secondsUntil)))
        if (retryAt != null) countdown = viewModelScope.launch { countDown(retryAt) }
        if (error.action == UiError.Action.OPEN_SETTINGS) openSettings()
    }

    private suspend fun countDown(retryAt: Instant) {
        while (true) {
            val seconds = secondsUntil(retryAt)
            updateFailed { it.copy(retryInSeconds = seconds) }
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

    private fun setContent(content: ReportContent) {
        _state.update { it.copy(content = content) }
    }

    private fun updateFailed(change: (ReportContent.Failed) -> ReportContent.Failed) {
        _state.update { state ->
            val failed = state.content as? ReportContent.Failed ?: return@update state
            state.copy(content = change(failed))
        }
    }

    /** Creates the ViewModel for one [ReportKey]; screens use `assistedMetroViewModel`. */
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(key: ReportKey): ReportViewModel
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
    }
}
