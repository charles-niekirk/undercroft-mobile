package live.undercroft.app.report

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.cash.turbine.test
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
import live.undercroft.app.search.ReportKey
import live.undercroft.core.error.UiError
import live.undercroft.core.report.ReportState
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
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class ReportViewModelTest {
    private val reports = FakeReportRepository()
    private val tabRouter = TabRouter()
    private val store = ViewModelStore()

    private val flood = TestReports.card("flood.zone", Category.FLOOD_RISK, Severity.RED)
    private val crime = TestReports.card("crime.street", Category.NEIGHBOURHOOD)
    private val radon = TestReports.card("ground.radon", Category.GROUND, Severity.CLEAR)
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

    /** A ViewModel in [store], as the nav entry decorator holds it. */
    private fun TestScope.viewModel(key: ReportKey = ReportKey("ZZ1 1ZZ")): ReportViewModel {
        val clock = SchedulerClock(testScheduler)
        val factory = viewModelFactory { initializer { ReportViewModel(key, reports, tabRouter, clock, NoLogo) } }
        return ViewModelProvider.create(store, factory)[ReportViewModel::class]
    }

    private val ReportViewModel.content get() = state.value.content

    @Test
    fun itStreamsTheKeysReportAtOnce() =
        runTest {
            val viewModel = viewModel(ReportKey("ZZ1 1ZZ", "900000000001"))
            assertEquals(1, reports.calls.size)
            assertEquals("ZZ1 1ZZ", reports.last.postcode)
            assertEquals("900000000001", reports.last.uprn)
            assertEquals(
                ReportUiState("ZZ1 1ZZ", "900000000001", ReportContent.InProgress(emptyList())),
                viewModel.state.value,
            )
        }

    @Test
    fun streamedCardsAreGroupedByCategoryInAFixedOrder() =
        runTest {
            val viewModel = viewModel()
            viewModel.state.test {
                assertEquals(ReportContent.InProgress(emptyList()), awaitItem().content)
                reports.emit(ReportState.Streaming(mapOf(radon.id to radon)))
                assertEquals(
                    listOf(CardGroup(Category.GROUND, listOf(radon))),
                    assertIs<ReportContent.InProgress>(awaitItem().content).groups,
                )
                reports.emit(ReportState.Streaming(listOf(radon, crime, coal, flood).associateBy { it.id }))
                // Category order, not arrival order; arrival order within a category.
                assertEquals(
                    listOf(
                        CardGroup(Category.FLOOD_RISK, listOf(flood)),
                        CardGroup(Category.NEIGHBOURHOOD, listOf(crime)),
                        CardGroup(Category.GROUND, listOf(radon, coal)),
                    ),
                    assertIs<ReportContent.InProgress>(awaitItem().content).groups,
                )
            }
        }

    @Test
    fun anUnrecognisedCategoryComesLast() {
        val other = TestReports.card("new.thing", Category.UNRECOGNISED)
        val groups = groupByCategory(listOf(other, crime))
        assertEquals(listOf(Category.NEIGHBOURHOOD, Category.UNRECOGNISED), groups.map { it.category })
    }

    @Test
    fun theCompleteReportIsInCardIdOrder() =
        runTest {
            val viewModel = viewModel()
            val cards = listOf(flood, crime, radon, coal)
            val summary = TestReports.summary(cards)
            reports.emit(ReportState.Streaming(listOf(radon, crime, coal, flood).associateBy { it.id }))
            reports.end(ReportState.Complete(summary, cards))
            runCurrent()
            assertEquals(ReportContent.Complete(summary, cards), viewModel.content)
            assertTrue(reports.last.ended)
        }

    @Test
    fun aFailureDiscardsTheCardsAndOffersRetry() =
        runTest {
            val viewModel = viewModel()
            reports.emit(ReportState.Streaming(mapOf(flood.id to flood)))
            reports.end(ReportState.Failed(UiError.Generic(UiError.Generic.Reason.NETWORK)))
            runCurrent()
            val failed = assertIs<ReportContent.Failed>(viewModel.content)
            assertEquals(UiError.Generic(UiError.Generic.Reason.NETWORK), failed.error)
            assertTrue(failed.canRetry)

            viewModel.retry()
            assertEquals(2, reports.calls.size)
            assertEquals(ReportContent.InProgress(emptyList()), viewModel.content)
            assertEquals(AppTab.SEARCH, tabRouter.selected.value)
        }

    @Test
    fun retryAfterCountsDownAndKeepsRetryDisabledUntilItEnds() =
        runTest {
            val viewModel = viewModel()
            val clock = SchedulerClock(testScheduler)
            // 2.5 s: the count shows 3, then 2 after half a second, then 1, then Retry.
            val retryAt = clock.now() + 2_500.milliseconds
            val error = UiError.TryLater(UiError.TryLater.Reason.RATE_LIMITED, 3.seconds, retryAt)
            viewModel.state.test {
                skipItems(1)
                reports.end(ReportState.Failed(error))
                assertEquals(ReportContent.Failed(error, retryInSeconds = 3), awaitItem().content)

                viewModel.retry()
                assertEquals(1, reports.calls.size, "Retry is disabled during the countdown")

                advanceTimeBy(499.milliseconds)
                expectNoEvents()
                advanceTimeBy(1.milliseconds)
                runCurrent()
                assertEquals(2L, assertIs<ReportContent.Failed>(awaitItem().content).retryInSeconds)
                advanceTimeBy(1.seconds)
                runCurrent()
                assertEquals(1L, assertIs<ReportContent.Failed>(awaitItem().content).retryInSeconds)
                viewModel.retry()
                assertEquals(1, reports.calls.size)
                advanceTimeBy(1.seconds)
                runCurrent()
                val ended = assertIs<ReportContent.Failed>(awaitItem().content)
                assertNull(ended.retryInSeconds)
                assertTrue(ended.canRetry)

                viewModel.retry()
                assertEquals(2, reports.calls.size)
                assertEquals(ReportContent.InProgress(emptyList()), awaitItem().content)
            }
        }

    @Test
    fun tryLaterWithoutRetryAfterCanRetryAtOnce() =
        runTest {
            val viewModel = viewModel()
            val error = UiError.TryLater(UiError.TryLater.Reason.OVERLOADED, retryAfter = null, retryAt = null)
            reports.end(ReportState.Failed(error))
            runCurrent()
            assertEquals(ReportContent.Failed(error, retryInSeconds = null), viewModel.content)
            assertTrue(assertIs<ReportContent.Failed>(viewModel.content).canRetry)
        }

    @Test
    fun aRefusedKeySendsTheUserToSettings() =
        runTest {
            val viewModel = viewModel()
            reports.end(ReportState.Failed(UiError.KeyRefused))
            runCurrent()
            assertEquals(AppTab.SETTINGS, tabRouter.selected.value)
            // Back on Search after fixing the key, they can ask again.
            assertTrue(assertIs<ReportContent.Failed>(viewModel.content).canRetry)
        }

    @Test
    fun noKeySendsTheUserToSettings() =
        runTest {
            val viewModel = viewModel()
            reports.end(ReportState.Failed(UiError.NoKey))
            runCurrent()
            assertEquals(AppTab.SETTINGS, tabRouter.selected.value)
            assertEquals(UiError.NoKey, assertIs<ReportContent.Failed>(viewModel.content).error)
        }

    @Test
    fun anInvalidPostcodeOffersNoRetry() =
        runTest {
            val viewModel = viewModel()
            reports.end(ReportState.Failed(UiError.InvalidQuery(UiError.InvalidQuery.Reason.POSTCODE_NOT_FOUND)))
            runCurrent()
            val failed = assertIs<ReportContent.Failed>(viewModel.content)
            assertFalse(failed.retryOffered)
            viewModel.retry()
            assertEquals(1, reports.calls.size)
            assertEquals(AppTab.SEARCH, tabRouter.selected.value)
        }

    @Test
    fun leavingTheScreenCancelsTheStream() =
        runTest {
            viewModel()
            reports.emit(ReportState.Streaming(mapOf(flood.id to flood)))
            runCurrent()
            assertFalse(reports.last.ended)
            // Popping the entry clears its ViewModelStore.
            store.clear()
            runCurrent()
            assertTrue(reports.last.ended)
        }
}
