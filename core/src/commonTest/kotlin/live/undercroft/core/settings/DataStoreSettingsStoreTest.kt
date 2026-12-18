package live.undercroft.core.settings

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DataStoreSettingsStoreTest {
    @Test
    fun theBaseUrlDefaultsToThePublicApi() =
        runTest {
            val store = DataStoreSettingsStore(InMemoryPreferencesDataStore())
            store.baseUrl.test {
                assertEquals(BaseUrlPolicy.DEFAULT_BASE_URL, awaitItem())
            }
        }

    @Test
    fun aSavedBaseUrlIsReadBackAndCanBeReset() =
        runTest {
            val store = DataStoreSettingsStore(InMemoryPreferencesDataStore())
            store.baseUrl.test {
                assertEquals(BaseUrlPolicy.DEFAULT_BASE_URL, awaitItem())
                store.setBaseUrl("http://localhost:8080")
                assertEquals("http://localhost:8080", awaitItem())
                store.resetBaseUrl()
                assertEquals(BaseUrlPolicy.DEFAULT_BASE_URL, awaitItem())
            }
        }
}
