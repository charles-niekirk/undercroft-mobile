package live.undercroft.core.client

import io.ktor.client.engine.mock.MockEngine
import io.ktor.http.HttpMethod
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import live.undercroft.core.settings.FakeSettingsStore
import live.undercroft.core.settings.InMemorySecretStore
import live.undercroft.core.testing.FixtureApi
import live.undercroft.core.testing.Fixtures
import undercroft.client.UndercroftClient
import kotlin.test.Test
import kotlin.test.assertEquals

class KeyCheckTest {
    private suspend fun TestScope.check(
        secret: String? = Fixtures.API_KEY,
        api: FixtureApi = FixtureApi(),
    ): KeyCheckResult {
        val provider =
            ClientProvider(InMemorySecretStore(secret), FakeSettingsStore(), backgroundScope) { baseUrl, key ->
                UndercroftClient(baseUrl, key.value, api.engine)
            }
        provider.state.first { it != ClientState.Loading }
        return provider.checkKey()
    }

    @Test
    fun theFixtureKeyIsAccepted() =
        runTest {
            val api = FixtureApi()
            assertEquals(KeyCheckResult.Accepted, check(api = api))
            assertEquals(
                "/v1/sources",
                api.requests
                    .single()
                    .url.encodedPath,
            )
        }

    @Test
    fun withNoKeyNothingIsSent() =
        runTest {
            val api = FixtureApi()
            assertEquals(KeyCheckResult.NoKey, check(secret = null, api = api))
            assertEquals(0, api.requests.size)
        }

    @Test
    fun anotherKeyIsRefused() =
        runTest {
            assertEquals(KeyCheckResult.Refused, check(secret = "uc_live_0123456789ab_${"f".repeat(64)}"))
        }

    @Test
    fun rateLimitingCarriesRetryAfter() =
        runTest {
            val api = FixtureApi { problem(HttpMethod.Get, "/v1/sources", "rate-limited", retryAfterSeconds = 30) }
            assertEquals(KeyCheckResult.Busy(30), check(api = api))
        }

    @Test
    fun anOverloadedServerIsBusy() =
        runTest {
            val api = FixtureApi { problem(HttpMethod.Get, "/v1/sources", "overloaded", retryAfterSeconds = 1) }
            assertEquals(KeyCheckResult.Busy(1), check(api = api))
        }

    @Test
    fun otherProblemsAreFailures() =
        runTest {
            val api = FixtureApi { problem(HttpMethod.Get, "/v1/sources", "internal") }
            assertEquals(KeyCheckResult.Failed(500, "internal"), check(api = api))
        }

    @Test
    fun aDroppedConnectionIsUnreachable() =
        runTest {
            val engine = MockEngine { throw IOException("connection refused") }
            val secrets = InMemorySecretStore(Fixtures.API_KEY)
            val provider =
                ClientProvider(secrets, FakeSettingsStore(), backgroundScope) { url, key ->
                    UndercroftClient(url, key.value, engine)
                }
            provider.state.first { it != ClientState.Loading }
            assertEquals(KeyCheckResult.Unreachable, provider.checkKey())
        }
}
