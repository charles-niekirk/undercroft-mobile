package live.undercroft.app.address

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
import live.undercroft.app.report.SchedulerClock
import live.undercroft.app.search.AddressPickerKey
import live.undercroft.core.address.AddressLookup
import live.undercroft.core.error.UiError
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
class AddressPickerViewModelTest {
    private val addresses = FakeAddressRepository()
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

    /** A ViewModel in [store], as the nav entry decorator holds it. */
    private fun TestScope.viewModel(key: AddressPickerKey = AddressPickerKey("ZZ1 1ZZ")): AddressPickerViewModel {
        val clock = SchedulerClock(testScheduler)
        val factory = viewModelFactory { initializer { AddressPickerViewModel(key, addresses, tabRouter, clock) } }
        return ViewModelProvider.create(store, factory)[AddressPickerViewModel::class]
    }

    private val AddressPickerViewModel.content get() = state.value.content

    @Test
    fun itLooksUpTheKeysPostcodeAtOnce() =
        runTest {
            val viewModel = viewModel()
            assertEquals(listOf("ZZ1 1ZZ"), addresses.calls.map { it.postcode })
            assertEquals(AddressPickerUiState("ZZ1 1ZZ", AddressContent.Loading), viewModel.state.value)
        }

    @Test
    fun theListIsHeldInTheStateAsTheApiSentIt() =
        runTest {
            val viewModel = viewModel()
            val list = testAddressList()
            addresses.answer(AddressLookup.Found(list))
            assertEquals(AddressContent.Loaded(list), viewModel.content)
        }

    @Test
    fun aFailureIsShownWithItsError() =
        runTest {
            val viewModel = viewModel()
            val error = UiError.InvalidQuery(UiError.InvalidQuery.Reason.POSTCODE_NOT_FOUND)
            addresses.answer(AddressLookup.Failed(error))
            assertEquals(AddressContent.Failed(error), viewModel.content)
            assertEquals(AppTab.SEARCH, tabRouter.selected.value)
        }

    @Test
    fun aMissingOrRefusedKeySendsTheUserToSettings() =
        runTest {
            viewModel()
            addresses.answer(AddressLookup.Failed(UiError.NoKey))
            assertEquals(AppTab.SETTINGS, tabRouter.selected.value)
        }

    @Test
    fun retryAsksAgainAfterAFailure() =
        runTest {
            val viewModel = viewModel()
            addresses.answer(AddressLookup.Failed(UiError.Generic(UiError.Generic.Reason.NETWORK)))
            viewModel.retry()
            assertEquals(2, addresses.calls.size)
            assertEquals(AddressContent.Loading, viewModel.content)
            val list = testAddressList()
            addresses.answer(AddressLookup.Found(list))
            assertEquals(AddressContent.Loaded(list), viewModel.content)
        }

    @Test
    fun retryDoesNothingWhenThereIsNoFailure() =
        runTest {
            val viewModel = viewModel()
            viewModel.retry()
            assertEquals(1, addresses.calls.size)
        }

    @Test
    fun retryAfterCountsDownAndKeepsRetryDisabledUntilItEnds() =
        runTest {
            val viewModel = viewModel()
            val clock = SchedulerClock(testScheduler)
            val error =
                UiError.TryLater(UiError.TryLater.Reason.RATE_LIMITED, 3.seconds, clock.now() + 2_500.milliseconds)
            addresses.answer(AddressLookup.Failed(error))
            assertEquals(AddressContent.Failed(error, retryInSeconds = 3), viewModel.content)
            viewModel.retry()
            assertEquals(1, addresses.calls.size)
            advanceTimeBy(600.milliseconds)
            runCurrent()
            assertEquals(2L, assertIs<AddressContent.Failed>(viewModel.content).retryInSeconds)
            advanceTimeBy(2_000.milliseconds)
            runCurrent()
            val ended = assertIs<AddressContent.Failed>(viewModel.content)
            assertNull(ended.retryInSeconds)
            assertTrue(ended.canRetry)
            viewModel.retry()
            assertEquals(2, addresses.calls.size)
        }

    @Test
    fun aFailureWithACountdownCannotRetryYet() {
        assertFalse(AddressContent.Failed(UiError.NoKey, retryInSeconds = 2).canRetry)
    }

    @Test
    fun poppingTheScreenCancelsTheRequest() =
        runTest {
            viewModel()
            runCurrent()
            store.clear()
            runCurrent()
            assertTrue(addresses.last.cancelled)
        }
}
