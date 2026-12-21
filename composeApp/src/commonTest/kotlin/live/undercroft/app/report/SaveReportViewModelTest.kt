package live.undercroft.app.report

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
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
import live.undercroft.core.saved.SaveResult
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
class SaveReportViewModelTest {
    private val saver = FakeReportSaver()
    private val tabRouter = TabRouter()
    private val store = ViewModelStore()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        store.clear()
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel(key: ReportKey = ReportKey("ZZ1 1ZZ", "900000000001")): SaveReportViewModel {
        val clock = SchedulerClock(testScheduler)
        val factory = viewModelFactory { initializer { SaveReportViewModel(key, saver, tabRouter, clock) } }
        return ViewModelProvider.create(store, factory)[SaveReportViewModel::class]
    }

    private fun tryLater(
        reason: UiError.TryLater.Reason,
        seconds: Long,
    ) = SaveResult.Failed(
        UiError.TryLater(
            reason,
            retryAfter = seconds.seconds,
            retryAt = kotlin.time.Instant.parse("2026-12-18T09:00:00Z") + seconds.seconds,
        ),
    )

    @Test
    fun nothingIsSavedUntilTheUserAsks() =
        runTest {
            val viewModel = viewModel()
            assertEquals(SaveUiState.Idle, viewModel.state.value)
            assertEquals(0, saver.calls.size)
        }

    @Test
    fun savingSendsTheKeysPostcodeAndUprnOnce() =
        runTest {
            val viewModel = viewModel()
            viewModel.saveAndShare()
            viewModel.saveAndShare()
            assertEquals(SaveUiState.Saving, viewModel.state.value)
            assertEquals(1, saver.calls.size)
            assertEquals("ZZ1 1ZZ", saver.last.postcode)
            assertEquals("900000000001", saver.last.uprn)
        }

    @Test
    fun aPostcodeOnlyReportIsSavedWithNoUprn() =
        runTest {
            val viewModel = viewModel(ReportKey("ZZ1 1ZZ"))
            viewModel.saveAndShare()
            assertNull(saver.last.uprn)
        }

    @Test
    fun aSavedReportAsksForTheShareSheetOnce() =
        runTest {
            val viewModel = viewModel()
            viewModel.saveAndShare()
            saver.finish(SaveResult.Saved(SAVED_REF))
            assertEquals(SaveUiState.Saved(SAVED_REF, sharePending = true), viewModel.state.value)
            viewModel.shareOpened()
            assertEquals(SaveUiState.Saved(SAVED_REF, sharePending = false), viewModel.state.value)
        }

    @Test
    fun sharingAgainMakesNoNewRequest() =
        runTest {
            val viewModel = viewModel()
            viewModel.saveAndShare()
            saver.finish(SaveResult.Saved(SAVED_REF))
            viewModel.shareOpened()
            viewModel.saveAndShare()
            assertEquals(SaveUiState.Saved(SAVED_REF, sharePending = true), viewModel.state.value)
            assertEquals(1, saver.calls.size)
        }

    @Test
    fun reportExpiringCountsDownAndThenAllowsARetry() =
        runTest {
            val viewModel = viewModel()
            viewModel.saveAndShare()
            saver.finish(tryLater(UiError.TryLater.Reason.REPORT_EXPIRING, seconds = 3))
            val failed = assertIs<SaveUiState.Failed>(viewModel.state.value)
            assertEquals(3L, failed.retryInSeconds)
            assertFalse(failed.canRetry)

            // Retry does nothing while the countdown runs.
            viewModel.saveAndShare()
            assertEquals(1, saver.calls.size)

            advanceTimeBy(1_000.milliseconds)
            runCurrent()
            assertEquals(2L, (viewModel.state.value as SaveUiState.Failed).retryInSeconds)
            advanceTimeBy(2_000.milliseconds)
            runCurrent()
            val ended = assertIs<SaveUiState.Failed>(viewModel.state.value)
            assertNull(ended.retryInSeconds)
            assertTrue(ended.canRetry)

            viewModel.saveAndShare()
            assertEquals(2, saver.calls.size)
            assertEquals(SaveUiState.Saving, viewModel.state.value)
        }

    @Test
    fun theSavedReportLimitCountsDownToo() =
        runTest {
            val viewModel = viewModel()
            viewModel.saveAndShare()
            saver.finish(tryLater(UiError.TryLater.Reason.SAVED_REPORT_LIMIT, seconds = 90))
            val failed = assertIs<SaveUiState.Failed>(viewModel.state.value)
            assertEquals(90L, failed.retryInSeconds)
            assertIs<UiError.TryLater>(failed.error)
            assertFalse(failed.canRetry)
        }

    @Test
    fun aLimitWithNoRetryAfterCanBeRetriedAtOnce() =
        runTest {
            val viewModel = viewModel()
            viewModel.saveAndShare()
            saver.finish(
                SaveResult.Failed(UiError.TryLater(UiError.TryLater.Reason.SAVED_REPORT_LIMIT, null, null)),
            )
            assertTrue(assertIs<SaveUiState.Failed>(viewModel.state.value).canRetry)
        }

    @Test
    fun aRetryThatSucceedsClearsTheFailure() =
        runTest {
            val viewModel = viewModel()
            viewModel.saveAndShare()
            saver.finish(SaveResult.Failed(UiError.Generic(UiError.Generic.Reason.NETWORK)))
            assertTrue(assertIs<SaveUiState.Failed>(viewModel.state.value).canRetry)
            viewModel.saveAndShare()
            saver.finish(SaveResult.Saved(SAVED_REF))
            assertEquals(SaveUiState.Saved(SAVED_REF, sharePending = true), viewModel.state.value)
        }

    @Test
    fun aRefusedKeyOffersSettingsAndDoesNotJumpThere() =
        runTest {
            val viewModel = viewModel()
            viewModel.saveAndShare()
            saver.finish(SaveResult.Failed(UiError.KeyRefused))
            assertEquals(AppTab.SEARCH, tabRouter.selected.value)
            viewModel.openSettings()
            assertEquals(AppTab.SETTINGS, tabRouter.selected.value)
        }

    @Test
    fun leavingTheScreenCancelsTheSave() =
        runTest {
            val viewModel = viewModel()
            viewModel.saveAndShare()
            assertFalse(saver.last.cancelled)
            // Popping the entry clears its ViewModelStore.
            store.clear()
            assertTrue(saver.last.cancelled)
            assertEquals(SaveUiState.Saving, viewModel.state.value)
        }
}
