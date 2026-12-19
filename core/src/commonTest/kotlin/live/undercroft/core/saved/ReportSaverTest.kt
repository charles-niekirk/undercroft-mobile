package live.undercroft.core.saved

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import live.undercroft.core.client.ClientProvider
import live.undercroft.core.client.ClientState
import live.undercroft.core.error.UiError
import live.undercroft.core.settings.FakeSettingsStore
import live.undercroft.core.settings.InMemorySecretStore
import live.undercroft.core.testing.FixedClock
import live.undercroft.core.testing.FixtureApi
import live.undercroft.core.testing.Fixtures
import undercroft.client.UndercroftClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class ReportSaverTest {
    private val clock = FixedClock(Instant.parse("2026-12-18T09:00:00Z"))

    private suspend fun TestScope.saver(
        api: FixtureApi,
        secret: String? = Fixtures.API_KEY,
    ): ReportSaver {
        val provider =
            ClientProvider(InMemorySecretStore(secret), FakeSettingsStore(), backgroundScope) { baseUrl, key ->
                UndercroftClient(baseUrl, key.value, api.engine)
            }
        provider.state.first { it != ClientState.Loading }
        return ApiReportSaver(provider, clock)
    }

    private fun failure(result: SaveResult): UiError = assertIs<SaveResult.Failed>(result).error

    @Test
    fun aSaveReturnsOnlyWhereToFindTheReportAgain() =
        runTest {
            val api = FixtureApi()
            val saved =
                assertIs<SaveResult.Saved>(saver(api).save(Fixtures.POSTCODE, Fixtures.UPRN)).report
            assertEquals(
                SavedReportRef(
                    id = Fixtures.SAVED_REPORT_ID,
                    postcode = Fixtures.POSTCODE,
                    uprn = Fixtures.UPRN,
                    savedAt = Instant.parse("2026-12-11T09:30:01Z"),
                    expiresAt = Instant.parse("2026-12-25T09:30:00Z"),
                ),
                saved,
            )
            val request = api.requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/v1/reports", request.url.encodedPath)
            assertEquals("""{"postcode":"ZZ1 1ZZ","uprn":"900000000001"}""", bodyText(api))
        }

    @Test
    fun aPostcodeOnlySaveSendsNoUprn() =
        runTest {
            val api = FixtureApi()
            val saved = assertIs<SaveResult.Saved>(saver(api).save(Fixtures.POSTCODE, null)).report
            assertNull(saved.uprn)
            assertEquals("""{"postcode":"ZZ1 1ZZ"}""", bodyText(api))
        }

    @Test
    fun reportExpiringIsATryLaterWithItsRetryAfter() =
        runTest {
            val api =
                FixtureApi { problem(HttpMethod.Post, "/v1/reports", "report-expiring", retryAfterSeconds = 1_800) }
            assertEquals(
                UiError.TryLater(
                    UiError.TryLater.Reason.REPORT_EXPIRING,
                    retryAfter = 1_800.seconds,
                    retryAt = clock.now() + 1_800.seconds,
                ),
                failure(saver(api).save(Fixtures.POSTCODE, Fixtures.UPRN)),
            )
        }

    @Test
    fun theSavedReportLimitIsATryLaterWithItsRetryAfter() =
        runTest {
            val api =
                FixtureApi { problem(HttpMethod.Post, "/v1/reports", "saved-report-limit", retryAfterSeconds = 86_400) }
            assertEquals(
                UiError.TryLater(
                    UiError.TryLater.Reason.SAVED_REPORT_LIMIT,
                    retryAfter = 86_400.seconds,
                    retryAt = clock.now() + 86_400.seconds,
                ),
                failure(saver(api).save(Fixtures.POSTCODE, null)),
            )
        }

    @Test
    fun aLimitWithNoRetryAfterCanBeTriedAtOnce() =
        runTest {
            val api = FixtureApi { problem(HttpMethod.Post, "/v1/reports", "saved-report-limit") }
            assertEquals(
                UiError.TryLater(UiError.TryLater.Reason.SAVED_REPORT_LIMIT, retryAfter = null, retryAt = null),
                failure(saver(api).save(Fixtures.POSTCODE, null)),
            )
        }

    @Test
    fun aRefusedKeyIsKeyRefused() =
        runTest {
            val api = FixtureApi(requireKey = true)
            // The fixture API wants its own key; the saved one is another.
            val other = "uc_live_111111111111_" + "1".repeat(64)
            assertEquals(UiError.KeyRefused, failure(saver(api, secret = other).save(Fixtures.POSTCODE, null)))
        }

    @Test
    fun anInvalidPostcodeIsAQueryError() =
        runTest {
            val api = FixtureApi { problem(HttpMethod.Post, "/v1/reports", "invalid-postcode") }
            assertEquals(
                UiError.InvalidQuery(UiError.InvalidQuery.Reason.INVALID_POSTCODE),
                failure(saver(api).save("nonsense", null)),
            )
        }

    @Test
    fun aDroppedConnectionIsANetworkFailure() =
        runTest {
            val engine = MockEngine { throw IOException("connection reset") }
            val provider =
                ClientProvider(InMemorySecretStore(Fixtures.API_KEY), FakeSettingsStore(), backgroundScope) {
                    url,
                    key,
                    ->
                    UndercroftClient(url, key.value, engine)
                }
            provider.state.first { it != ClientState.Loading }
            assertEquals(
                UiError.Generic(UiError.Generic.Reason.NETWORK),
                failure(ApiReportSaver(provider, clock).save(Fixtures.POSTCODE, null)),
            )
        }

    @Test
    fun anAnswerThatIsNotASavedReportIsUnexpected() =
        runTest {
            val engine = MockEngine { respond("<html>proxy</html>", HttpStatusCode.Created) }
            val provider =
                ClientProvider(InMemorySecretStore(Fixtures.API_KEY), FakeSettingsStore(), backgroundScope) {
                    url,
                    key,
                    ->
                    UndercroftClient(url, key.value, engine)
                }
            provider.state.first { it != ClientState.Loading }
            assertEquals(
                UiError.Generic(UiError.Generic.Reason.UNEXPECTED_RESPONSE),
                failure(ApiReportSaver(provider, clock).save(Fixtures.POSTCODE, null)),
            )
        }

    @Test
    fun withNoKeyNothingIsSent() =
        runTest {
            val api = FixtureApi()
            assertEquals(UiError.NoKey, failure(saver(api, secret = null).save(Fixtures.POSTCODE, null)))
            assertEquals(0, api.requests.size)
        }

    private fun bodyText(api: FixtureApi): String =
        (api.requests.single().body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
}
