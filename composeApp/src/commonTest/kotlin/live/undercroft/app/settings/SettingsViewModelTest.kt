package live.undercroft.app.settings

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import live.undercroft.core.client.ClientProvider
import live.undercroft.core.client.KeyCheckResult
import live.undercroft.core.settings.ApiKey
import live.undercroft.core.settings.BaseUrlPolicy
import live.undercroft.core.settings.BaseUrlProblem
import live.undercroft.core.settings.PlatformServices
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull

private val SettingsViewModel.keyText: String get() = keyField.text.toString()

/** What the screen does as the user types: edit the field, then tell the ViewModel. */
private fun SettingsViewModel.type(text: String) {
    keyField.setTextAndPlaceCursorAtEnd(text)
    onKeyEdited()
}

private fun SettingsViewModel.typeBaseUrl(text: String) {
    baseUrlField.setTextAndPlaceCursorAtEnd(text)
    onBaseUrlEdited()
}

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val secrets = InMemorySecretStore()
    private val settings = FakeSettingsStore()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel(
        secretStore: InMemorySecretStore = secrets,
        policy: BaseUrlPolicy = BaseUrlPolicy(),
        debugApiKey: String? = null,
    ): SettingsViewModel {
        val platform = PlatformServices(secretStore, settings, policy, debugApiKey?.let(ApiKey::parse))
        val clients = ClientProvider(secretStore, settings, backgroundScope)
        return SettingsViewModel(clients, settings, platform).also { vm ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
            runCurrent()
        }
    }

    @Test
    fun startsWithNoKeyAndTheDefaultServer() =
        runTest {
            val vm = viewModel()
            val state = vm.state.value
            assertEquals(SavedKey.None, state.savedKey)
            assertEquals(BaseUrlPolicy.DEFAULT_BASE_URL, state.baseUrl)
            assertEquals(BaseUrlPolicy.DEFAULT_BASE_URL, vm.baseUrlField.text.toString())
            assertEquals("", vm.keyText)
        }

    @Test
    fun aSavedKeyShowsMasked() =
        runTest {
            secrets.secret = TestKeys.KEY
            assertEquals(SavedKey.Saved("uc_live_000000000000_••••"), viewModel().state.value.savedKey)
        }

    @Test
    fun aMalformedKeyIsRefusedAndNotStored() =
        runTest {
            val vm = viewModel()
            vm.type("uc_live_nope")
            vm.saveKey()
            runCurrent()
            assertEquals(KeyInputError.INVALID_FORMAT, vm.state.value.keyInputError)
            assertEquals(SavedKey.None, vm.state.value.savedKey)
            assertNull(secrets.secret)

            vm.type("uc_live_nope2")
            assertNull(vm.state.value.keyInputError)
        }

    @Test
    fun aWellFormedKeyIsStoredAndTheFieldCleared() =
        runTest {
            val vm = viewModel()
            vm.type("  ${TestKeys.OTHER}\n")
            vm.saveKey()
            runCurrent()
            assertEquals(TestKeys.OTHER, secrets.secret)
            assertEquals(SavedKey.Saved("uc_live_0123456789ab_••••"), vm.state.value.savedKey)
            assertEquals("", vm.keyText)
            assertNull(vm.state.value.keyInputError)
        }

    @Test
    fun aStoreThatRefusesTheKeyIsReported() =
        runTest {
            val vm = viewModel(secretStore = InMemorySecretStore(failWrites = true))
            vm.type(TestKeys.KEY)
            vm.saveKey()
            runCurrent()
            assertEquals(KeyInputError.SAVE_FAILED, vm.state.value.keyInputError)
            assertEquals(SavedKey.None, vm.state.value.savedKey)
        }

    @Test
    fun removingTheKeyClearsIt() =
        runTest {
            secrets.secret = TestKeys.KEY
            val vm = viewModel()
            vm.removeKey()
            runCurrent()
            assertEquals(SavedKey.None, vm.state.value.savedKey)
            assertNull(secrets.secret)
        }

    @Test
    fun checkingWithNoKeySendsNothing() =
        runTest {
            val vm = viewModel()
            vm.checkKey()
            runCurrent()
            assertEquals(KeyCheck.Done(KeyCheckResult.NoKey), vm.state.value.keyCheck)
        }

    @Test
    fun aBaseUrlIsCheckedThenSavedNormalised() =
        runTest {
            val vm = viewModel()
            vm.typeBaseUrl("not a url")
            vm.saveBaseUrl()
            assertEquals(BaseUrlProblem.NOT_A_URL, vm.state.value.baseUrlError)

            vm.typeBaseUrl("https://staging.undercroft.test/")
            assertNull(vm.state.value.baseUrlError)
            vm.saveBaseUrl()
            runCurrent()
            assertEquals("https://staging.undercroft.test", settings.baseUrl.value)
            assertEquals("https://staging.undercroft.test", vm.baseUrlField.text.toString())
            assertFalse(vm.state.value.baseUrlIsDefault)

            vm.resetBaseUrl()
            runCurrent()
            assertEquals(BaseUrlPolicy.DEFAULT_BASE_URL, vm.state.value.baseUrl)
            assertEquals(BaseUrlPolicy.DEFAULT_BASE_URL, vm.baseUrlField.text.toString())
        }

    @Test
    fun releaseBuildsRefusePlainHttp() =
        runTest {
            val vm = viewModel()
            vm.typeBaseUrl("http://localhost:8080")
            vm.saveBaseUrl()
            assertEquals(BaseUrlProblem.CLEARTEXT_NOT_ALLOWED, vm.state.value.baseUrlError)
            assertEquals(BaseUrlPolicy.DEFAULT_BASE_URL, settings.baseUrl.value)
            assertEquals(emptyList(), vm.state.value.cleartextHosts)
        }

    @Test
    fun debugBuildsAllowLocalHttp() =
        runTest {
            val vm = viewModel(policy = BaseUrlPolicy(BaseUrlPolicy.ANDROID_DEBUG_CLEARTEXT_HOSTS))
            vm.typeBaseUrl("http://10.0.2.2:8080")
            vm.saveBaseUrl()
            runCurrent()
            assertEquals("http://10.0.2.2:8080", settings.baseUrl.value)
            assertEquals(listOf("10.0.2.2", "localhost"), vm.state.value.cleartextHosts)
        }

    @Test
    fun aDebugKeyPrefillsTheFieldWhenNoneIsSaved() =
        runTest {
            val vm = viewModel(debugApiKey = TestKeys.OTHER)
            assertEquals(TestKeys.OTHER, vm.keyText)
            assertEquals(SavedKey.None, vm.state.value.savedKey)
            assertNull(secrets.secret)
        }

    @Test
    fun aDebugKeyDoesNotReplaceASavedOne() =
        runTest {
            secrets.secret = TestKeys.KEY
            val vm = viewModel(debugApiKey = TestKeys.OTHER)
            assertEquals("", vm.keyText)
            assertIs<SavedKey.Saved>(vm.state.value.savedKey)
        }

    @Test
    fun stateNeverPrintsTheTypedKey() =
        runTest {
            val vm = viewModel()
            vm.type(TestKeys.OTHER)
            assertFalse(
                vm.state.value
                    .toString()
                    .contains(TestKeys.OTHER.substringAfterLast('_')),
            )
        }
}
