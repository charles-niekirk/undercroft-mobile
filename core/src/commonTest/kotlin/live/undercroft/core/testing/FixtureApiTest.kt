package live.undercroft.core.testing

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import undercroft.client.ReportStreamEvent
import undercroft.client.UndercroftException
import undercroft.client.bodyOrThrow
import undercroft.client.model.Country
import undercroft.client.model.Precision
import undercroft.client.model.PrecisionFallback
import undercroft.client.model.ReportQuery
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull

class FixtureApiTest {
    @Test
    fun servesEachReportAtItsOwnQuery() =
        runTest {
            val reports = FixtureApi().client().reports
            assertEquals(
                Precision.BUILDING_UPRN,
                reports.report(Fixtures.POSTCODE, Fixtures.UPRN).bodyOrThrow().precision,
            )
            assertEquals(Precision.POSTCODE_CENTROID_ONLY, reports.report(Fixtures.POSTCODE).bodyOrThrow().precision)
            assertEquals(
                PrecisionFallback.UPRN_NOT_IN_POSTCODE,
                reports
                    .report(Fixtures.POSTCODE, Fixtures.UPRN_NOT_IN_POSTCODE)
                    .bodyOrThrow()
                    .precisionNote
                    ?.reason,
            )
            assertEquals(
                Country.WALES,
                reports
                    .report(Fixtures.POSTCODE_WALES)
                    .bodyOrThrow()
                    .jurisdiction.country,
            )
            assertEquals(
                Country.SCOTLAND,
                reports
                    .report(Fixtures.POSTCODE_SCOTLAND)
                    .bodyOrThrow()
                    .jurisdiction.country,
            )
            assertEquals(
                Country.NORTHERN_IRELAND,
                reports
                    .report(Fixtures.POSTCODE_NORTHERN_IRELAND, Fixtures.UPRN_NORTHERN_IRELAND)
                    .bodyOrThrow()
                    .jurisdiction.country,
            )
            assertNull(reports.addresses(Fixtures.POSTCODE_EPC_UNAVAILABLE).bodyOrThrow().addressNotice)
        }

    @Test
    fun streamsTheCompleteReportAndSendsTheKey() =
        runTest {
            val api = FixtureApi()
            val events = api.client().streamReport(Fixtures.POSTCODE, Fixtures.UPRN).toList()
            assertIs<ReportStreamEvent.Summary>(events.last())
            val request = api.requests.single()
            assertEquals("/v1/report/stream", request.url.encodedPath)
            assertEquals("Bearer ${Fixtures.API_KEY}", request.headers[HttpHeaders.Authorization])
        }

    @Test
    fun aRouteAddedLaterWinsOverTheDefaults() =
        runTest {
            val api = FixtureApi { stream(Fixtures.POSTCODE, Fixtures.UPRN, Fixtures.Streams.ERROR_EVENT) }
            val error =
                assertFailsWith<UndercroftException> {
                    api.client().streamReport(Fixtures.POSTCODE, Fixtures.UPRN).toList()
                }
            assertEquals("internal", error.slug)
        }

    @Test
    fun answersAsTheApiDoesWhenNothingMatches() =
        runTest {
            val api = FixtureApi()
            val unknownPostcode =
                assertFailsWith<UndercroftException> {
                    api
                        .client()
                        .reports
                        .report(Fixtures.POSTCODE_NOT_FOUND)
                        .bodyOrThrow()
                }
            assertEquals("postcode-not-found", unknownPostcode.slug)
            val noRoute =
                assertFailsWith<UndercroftException> {
                    api
                        .client()
                        .reports
                        .fetch("rpt_unknown")
                        .bodyOrThrow()
                }
            assertEquals("route-not-found", noRoute.slug)
            val noKey =
                assertFailsWith<UndercroftException> {
                    api
                        .client(apiKey = null)
                        .reports
                        .sources()
                        .bodyOrThrow()
                }
            assertEquals(401, noKey.status)
            assertEquals("unauthorized", noKey.slug)
        }

    @Test
    fun aProblemRouteCarriesItsRetryAfter() =
        runTest {
            val api = FixtureApi { problem(HttpMethod.Post, "/v1/reports", "report-expiring", retryAfterSeconds = 120) }
            val error =
                assertFailsWith<UndercroftException> {
                    api
                        .client()
                        .reports
                        .save(ReportQuery(Fixtures.POSTCODE))
                        .bodyOrThrow()
                }
            assertEquals(503, error.status)
            assertEquals("report-expiring", error.slug)
            assertEquals(120L, error.retryAfterSeconds)
        }
}
