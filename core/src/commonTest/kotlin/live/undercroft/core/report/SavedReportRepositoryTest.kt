package live.undercroft.core.report

import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import live.undercroft.core.client.ClientProvider
import live.undercroft.core.error.UiError
import live.undercroft.core.settings.FakeSettingsStore
import live.undercroft.core.settings.InMemorySecretStore
import live.undercroft.core.testing.FixedClock
import live.undercroft.core.testing.FixtureApi
import live.undercroft.core.testing.Fixtures
import undercroft.client.UndercroftClient
import undercroft.client.model.Precision
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class SavedReportRepositoryTest {
    private val secrets = InMemorySecretStore().apply { secret = Fixtures.API_KEY }
    private val clock = FixedClock()
    private var api = FixtureApi()

    @AfterTest
    fun tearDown() = api.close()

    private fun TestScope.repository(): SavedReportRepository {
        val provider =
            ClientProvider(secrets, FakeSettingsStore(), backgroundScope) { baseUrl, apiKey ->
                UndercroftClient(baseUrl, apiKey.value, api.engine)
            }
        return ClientSavedReportRepository(provider, clock)
    }

    @Test
    fun aSavedReportOpensWholeWithItsDates() =
        runTest {
            val loaded = assertIs<SavedReportState.Loaded>(repository().open(Fixtures.SAVED_REPORT_ID))

            assertEquals(Fixtures.SAVED_REPORT_ID, loaded.id)
            assertEquals(Instant.parse("2026-12-11T09:30:01Z"), loaded.savedAt)
            assertEquals(Instant.parse("2026-12-25T09:30:00Z"), loaded.expiresAt)
            assertEquals(Fixtures.POSTCODE, loaded.summary.query.postcode)
            assertEquals(Precision.BUILDING_UPRN, loaded.summary.precision)
            assertEquals(10, loaded.cards.size)
            assertEquals(loaded.cards.map { it.id }, loaded.summary.cardIds)
            assertTrue(loaded.summary.attributions.isNotEmpty())
        }

    @Test
    fun itAsksForTheIdItWasGivenWithTheKey() =
        runTest {
            repository().open(Fixtures.SAVED_REPORT_ID)

            val request = api.requests.single()
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/v1/reports/${Fixtures.SAVED_REPORT_ID}", request.url.encodedPath)
        }

    @Test
    fun anIdThatExpiredOrNeverWasIsNotFound() =
        runTest {
            api.close()
            api = FixtureApi { problem(HttpMethod.Get, "/v1/reports/rpt_gone", "saved-report-not-found") }

            assertEquals(SavedReportState.Failed(UiError.SavedReportNotFound), repository().open("rpt_gone"))
        }

    @Test
    fun aRefusedKeyIsSaidSo() =
        runTest {
            api.close()
            api = FixtureApi { problem(HttpMethod.Get, "/v1/reports/rpt_x", "unauthorized") }

            assertEquals(SavedReportState.Failed(UiError.KeyRefused), repository().open("rpt_x"))
        }

    @Test
    fun aBusyServerGivesACountdownFromRetryAfter() =
        runTest {
            api.close()
            api = FixtureApi { problem(HttpMethod.Get, "/v1/reports/rpt_x", "rate-limited", retryAfterSeconds = 30) }

            val failed = assertIs<SavedReportState.Failed>(repository().open("rpt_x"))
            val error = assertIs<UiError.TryLater>(failed.error)
            assertEquals(30.seconds, error.retryAfter)
            assertEquals(clock.now + 30.seconds, error.retryAt)
        }

    @Test
    fun aServerErrorIsGeneric() =
        runTest {
            api.close()
            api = FixtureApi { problem(HttpMethod.Get, "/v1/reports/rpt_x", "internal") }

            val failed = assertIs<SavedReportState.Failed>(repository().open("rpt_x"))
            assertIs<UiError.Generic>(failed.error)
        }

    @Test
    fun withNoKeyItFailsWithoutARequest() =
        runTest {
            secrets.secret = null

            assertEquals(SavedReportState.Failed(UiError.NoKey), repository().open(Fixtures.SAVED_REPORT_ID))
            assertTrue(api.requests.isEmpty())
        }
}
