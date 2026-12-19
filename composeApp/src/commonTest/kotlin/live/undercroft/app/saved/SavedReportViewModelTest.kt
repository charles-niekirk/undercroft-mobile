package live.undercroft.app.saved

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import live.undercroft.app.navigation.AppTab
import live.undercroft.app.navigation.TabRouter
import live.undercroft.app.report.NoLogo
import live.undercroft.app.report.ReportContent
import live.undercroft.app.report.SchedulerClock
import live.undercroft.app.report.TestReports
import live.undercroft.core.error.UiError
import live.undercroft.core.report.SavedReportRepository
import live.undercroft.core.report.SavedReportState
import undercroft.client.model.Category
import undercroft.client.model.Severity
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** A [SavedReportRepository] the test answers: each [open] waits for [answer]. */
private class FakeSavedReportRepository : SavedReportRepository {
    class Call(
        val id: String,
    ) {
        val answer = CompletableDeferred<SavedReportState>()
        var cancelled = false
    }

    val calls = mutableListOf<Call>()
    val last: Call get() = calls.last()

    override suspend fun open(id: String): SavedReportState {
        val call = Call(id).also { calls += it }
        try {
            return call.answer.await()
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            call.cancelled = true
            throw cancelled
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SavedReportViewModelTest {
    private val reports = FakeSavedReportRepository()
    private val tabRouter = TabRouter()
    private val store = ViewModelStore()
    private val id = "rpt_0f1e2d3c4b5a69788796a5b4c3d2e1f00f1e2d3c4b5a6978"

    private val flood = TestReports.card("flood.zone", Category.FLOOD_RISK, Severity.RED)
    private val coal = TestReports.card("ground.coal-mining", Category.GROUND, Severity.UNAVAILABLE)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        store.clear()
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel(): SavedReportViewModel {
        val clock = SchedulerClock(testScheduler)
        val factory =
            viewModelFactory {
                initializer { SavedReportViewModel(SavedReportKey(id), reports, tabRouter, clock, NoLogo) }
            }
        return ViewModelProvider.create(store, factory)[SavedReportViewModel::class]
    }

    private fun loaded() =
        SavedReportState.Loaded(
            id = id,
            savedAt = Instant.parse("2026-12-11T09:30:01Z"),
            expiresAt = Instant.parse("2026-12-25T09:30:00Z"),
            summary = TestReports.summary(listOf(flood, coal)),
            cards = listOf(flood, coal),
        )

    @Test
    fun itOpensTheKeysIdAtOnce() =
        runTest {
            val viewModel = viewModel()
            assertEquals(listOf(id), reports.calls.map { it.id })
            assertEquals(SavedReportUiState.Opening, viewModel.state.value)
        }

    @Test
    fun aLoadedReportIsWholeWithItsDates() =
        runTest {
            val viewModel = viewModel()
            reports.last.answer.complete(loaded())
            runCurrent()

            val state = assertIs<SavedReportUiState.Loaded>(viewModel.state.value)
            assertEquals(Instant.parse("2026-12-11T09:30:01Z"), state.savedAt)
            assertEquals(Instant.parse("2026-12-25T09:30:00Z"), state.expiresAt)
            assertEquals("ZZ1 1ZZ", state.report.postcode)
            val complete = assertIs<ReportContent.Complete>(state.report.content)
            assertEquals(listOf(flood, coal), complete.cards)
        }

    @Test
    fun anExpiredOrUnknownIdIsNotFoundAndOffersNoRetry() =
        runTest {
            val viewModel = viewModel()
            reports.last.answer.complete(SavedReportState.Failed(UiError.SavedReportNotFound))
            runCurrent()

            val failed = assertIs<SavedReportUiState.Failed>(viewModel.state.value)
            assertEquals(UiError.SavedReportNotFound, failed.error)
            assertFalse(failed.retryOffered)
            viewModel.retry()
            assertEquals(1, reports.calls.size)
            assertEquals(AppTab.SEARCH, tabRouter.selected.value)
        }

    @Test
    fun aServerErrorCanBeRetried() =
        runTest {
            val viewModel = viewModel()
            reports.last.answer.complete(SavedReportState.Failed(UiError.Generic(UiError.Generic.Reason.SERVER)))
            runCurrent()
            assertTrue(assertIs<SavedReportUiState.Failed>(viewModel.state.value).canRetry)

            viewModel.retry()
            assertEquals(SavedReportUiState.Opening, viewModel.state.value)
            assertEquals(2, reports.calls.size)
            reports.last.answer.complete(loaded())
            runCurrent()
            assertIs<SavedReportUiState.Loaded>(viewModel.state.value)
        }

    @Test
    fun aRefusedOrMissingKeySendsTheUserToSettings() =
        runTest {
            viewModel()
            reports.last.answer.complete(SavedReportState.Failed(UiError.KeyRefused))
            runCurrent()
            assertEquals(AppTab.SETTINGS, tabRouter.selected.value)
        }

    @Test
    fun retryWaitsOutRetryAfter() =
        runTest {
            val viewModel = viewModel()
            val clock = SchedulerClock(testScheduler)
            val error =
                UiError
                    .TryLater(
                        UiError.TryLater.Reason.RATE_LIMITED,
                        retryAfter = 3.seconds,
                        retryAt = clock.now() + 3.seconds,
                    )
            reports.last.answer.complete(SavedReportState.Failed(error))
            runCurrent()

            var failed = assertIs<SavedReportUiState.Failed>(viewModel.state.value)
            assertEquals(3L, failed.retryInSeconds)
            assertFalse(failed.canRetry)
            viewModel.retry()
            assertEquals(1, reports.calls.size)

            advanceTimeBy(2.seconds)
            runCurrent()
            assertEquals(1L, assertIs<SavedReportUiState.Failed>(viewModel.state.value).retryInSeconds)

            advanceTimeBy(1.seconds)
            runCurrent()
            failed = assertIs<SavedReportUiState.Failed>(viewModel.state.value)
            assertNull(failed.retryInSeconds)
            assertTrue(failed.canRetry)
            viewModel.retry()
            assertEquals(2, reports.calls.size)
        }

    @Test
    fun leavingTheScreenCancelsTheRequest() =
        runTest {
            viewModel()
            runCurrent()
            assertFalse(reports.last.cancelled)
            // Popping the entry clears its ViewModelStore.
            store.clear()
            runCurrent()
            assertTrue(reports.last.cancelled)
        }
}
