package live.undercroft.core.client

import app.cash.turbine.test
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import live.undercroft.core.settings.ApiKey
import live.undercroft.core.settings.BaseUrlPolicy
import live.undercroft.core.settings.FakeSettingsStore
import live.undercroft.core.settings.InMemorySecretStore
import live.undercroft.core.testing.FixtureApi
import live.undercroft.core.testing.Fixtures
import undercroft.client.UndercroftClient
import undercroft.client.bodyOrThrow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

class ClientProviderTest {
    private val api = FixtureApi()
    private val key = ApiKey.parse(Fixtures.API_KEY)!!
    private val otherKey = ApiKey.parse("uc_live_0123456789ab_${"f".repeat(64)}")!!
    private val secrets = InMemorySecretStore()
    private val settings = FakeSettingsStore()
    private val built = mutableListOf<Pair<String, ApiKey>>()

    private fun TestScope.provider() =
        ClientProvider(secrets, settings, backgroundScope) { baseUrl, apiKey ->
            built += baseUrl to apiKey
            UndercroftClient(baseUrl, apiKey.value, api.engine)
        }

    @Test
    fun noStoredKeyMeansNoKey() =
        runTest {
            provider().state.test {
                assertEquals(ClientState.Loading, awaitItem())
                assertEquals(ClientState.NoKey(BaseUrlPolicy.DEFAULT_BASE_URL), awaitItem())
            }
            assertEquals(emptyList(), built)
        }

    @Test
    fun aStoredKeyIsLoadedAtStart() =
        runTest {
            secrets.secret = Fixtures.API_KEY
            provider().state.test {
                assertEquals(ClientState.Loading, awaitItem())
                val ready = assertIs<ClientState.Ready>(awaitItem())
                assertEquals(key, ready.apiKey)
                assertEquals(BaseUrlPolicy.DEFAULT_BASE_URL, ready.baseUrl)
            }
        }

    @Test
    fun aMalformedStoredKeyIsTreatedAsNoKey() =
        runTest {
            secrets.secret = "not a key"
            provider().state.test {
                assertEquals(ClientState.Loading, awaitItem())
                assertIs<ClientState.NoKey>(awaitItem())
            }
        }

    @Test
    fun savingAKeyStoresItAndBuildsAClient() =
        runTest {
            val provider = provider()
            provider.state.test {
                skipItems(1)
                assertIs<ClientState.NoKey>(awaitItem())
                provider.saveKey(key)
                val ready = assertIs<ClientState.Ready>(awaitItem())
                assertEquals(key, ready.apiKey)
                assertEquals(Fixtures.API_KEY, secrets.secret)
                // The client sends the saved key.
                ready.client.reports
                    .sources()
                    .bodyOrThrow()
                assertEquals("Bearer ${Fixtures.API_KEY}", api.requests.last().headers[HttpHeaders.Authorization])
            }
        }

    @Test
    fun aNewBaseUrlRebuildsTheClientAndClosesTheOldOne() =
        runTest {
            secrets.secret = Fixtures.API_KEY
            val provider = provider()
            provider.state.test {
                skipItems(1)
                val first = assertIs<ClientState.Ready>(awaitItem())
                settings.setBaseUrl("https://example.test")
                val second = assertIs<ClientState.Ready>(awaitItem())
                assertEquals("https://example.test", second.baseUrl)
                assertEquals(listOf(BaseUrlPolicy.DEFAULT_BASE_URL to key, "https://example.test" to key), built)

                assertFails { first.client.reports.sources() }
                second.client.reports
                    .sources()
                    .bodyOrThrow()
            }
        }

    @Test
    fun aNewKeyRebuildsTheClientAndClosesTheOldOne() =
        runTest {
            secrets.secret = Fixtures.API_KEY
            val provider = provider()
            provider.state.test {
                skipItems(1)
                val first = assertIs<ClientState.Ready>(awaitItem())
                provider.saveKey(otherKey)
                val second = assertIs<ClientState.Ready>(awaitItem())
                assertEquals(otherKey, second.apiKey)
                assertFails { first.client.reports.sources() }
            }
        }

    @Test
    fun removingTheKeyClearsTheStoreAndClosesTheClient() =
        runTest {
            secrets.secret = Fixtures.API_KEY
            val provider = provider()
            provider.state.test {
                skipItems(1)
                val ready = assertIs<ClientState.Ready>(awaitItem())
                provider.removeKey()
                assertEquals(ClientState.NoKey(BaseUrlPolicy.DEFAULT_BASE_URL), awaitItem())
                assertNull(secrets.secret)
                assertFails { ready.client.reports.sources() }
            }
        }

    @Test
    fun anUnchangedSettingDoesNotRebuild() =
        runTest {
            secrets.secret = Fixtures.API_KEY
            val provider = provider()
            provider.state.test {
                skipItems(1)
                val ready = assertIs<ClientState.Ready>(awaitItem())
                settings.setBaseUrl(BaseUrlPolicy.DEFAULT_BASE_URL)
                provider.saveKey(key)
                expectNoEvents()
                assertSame(ready, provider.state.value)
                assertEquals(1, built.size)
            }
        }

    @Test
    fun closingTheProviderClosesTheClient() =
        runTest {
            secrets.secret = Fixtures.API_KEY
            val provider = provider()
            val ready = assertIs<ClientState.Ready>(provider.state.first { it is ClientState.Ready })
            provider.close()
            assertFails { ready.client.reports.sources() }
        }

    @Test
    fun stateNeverShowsTheSecret() =
        runTest {
            secrets.secret = Fixtures.API_KEY
            provider().state.test {
                skipItems(1)
                val ready = awaitItem()
                assertFalse(ready.toString().contains(Fixtures.API_KEY.substringAfterLast('_')), ready.toString())
            }
        }
}
