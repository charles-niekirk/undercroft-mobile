package live.undercroft.core.client

import app.cash.turbine.test
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import live.undercroft.core.error.UiError
import live.undercroft.core.report.ReportState
import live.undercroft.core.report.StreamingReportRepository
import live.undercroft.core.settings.ApiKey
import live.undercroft.core.settings.FakeSettingsStore
import live.undercroft.core.settings.InMemorySecretStore
import live.undercroft.core.testing.FixedClock
import live.undercroft.core.testing.FixtureApi
import live.undercroft.core.testing.Fixtures
import undercroft.client.ReportStreamEvent
import undercroft.client.UndercroftClient
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ClientReportEventSourceTest {
    private val api = FixtureApi()
    private val secrets = InMemorySecretStore()
    private val settings = FakeSettingsStore()

    @AfterTest
    fun tearDown() = api.close()

    private fun TestScope.provider() =
        ClientProvider(secrets, settings, backgroundScope) { baseUrl, apiKey ->
            UndercroftClient(baseUrl, apiKey.value, api.engine)
        }

    @Test
    fun itStreamsWithTheSavedKeysClient() =
        runTest {
            secrets.secret = Fixtures.API_KEY
            val events = ClientReportEventSource(provider()).streamReport(Fixtures.POSTCODE, Fixtures.UPRN).toList()
            assertEquals(10, events.count { it is ReportStreamEvent.Card })
            assertIs<ReportStreamEvent.Summary>(events.last())
            assertEquals(1, api.requests.size)
            assertEquals(
                "/v1/report/stream",
                api.requests
                    .single()
                    .url.encodedPath,
            )
        }

    @Test
    fun withNoKeyItFailsWithoutARequest() =
        runTest {
            val source = ClientReportEventSource(provider())
            assertFailsWith<NoKeyException> { source.streamReport(Fixtures.POSTCODE, null).toList() }
            assertTrue(api.requests.isEmpty())
        }

    @Test
    fun withNoKeyTheReportFailsWithNoKey() =
        runTest {
            val repository = StreamingReportRepository(ClientReportEventSource(provider()), FixedClock())
            repository.stream(Fixtures.POSTCODE).test {
                assertEquals(ReportState.Failed(UiError.NoKey), awaitItem())
                awaitComplete()
            }
        }

    @Test
    fun itWaitsForTheSavedKeyToBeRead() =
        runTest {
            secrets.secret = Fixtures.API_KEY
            // Collected before the provider has read the key: it must wait, not fail with NoKey.
            val provider = provider()
            assertEquals(ClientState.Loading, provider.state.value)
            val events = ClientReportEventSource(provider).streamReport(Fixtures.POSTCODE, Fixtures.UPRN).toList()
            assertIs<ReportStreamEvent.Summary>(events.last())
        }

    @Test
    fun aKeySavedLaterIsUsedByTheNextStream() =
        runTest {
            val provider = provider()
            val source = ClientReportEventSource(provider)
            assertFailsWith<NoKeyException> { source.streamReport(Fixtures.POSTCODE, null).toList() }
            provider.saveKey(ApiKey.parse(Fixtures.API_KEY)!!)
            provider.state.first { it is ClientState.Ready }
            val events = source.streamReport(Fixtures.POSTCODE, Fixtures.UPRN).toList()
            assertIs<ReportStreamEvent.Summary>(events.last())
        }
}
