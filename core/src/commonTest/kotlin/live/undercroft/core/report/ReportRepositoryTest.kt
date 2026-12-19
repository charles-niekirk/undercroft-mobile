package live.undercroft.core.report

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.writeStringUtf8
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.io.IOException
import live.undercroft.core.error.UiError
import live.undercroft.core.error.UiError.Generic
import live.undercroft.core.testing.FixedClock
import live.undercroft.core.testing.FixtureApi
import live.undercroft.core.testing.FixtureApi.FixtureResponse
import live.undercroft.core.testing.Fixtures
import undercroft.client.ReportStreamEvent
import undercroft.client.UndercroftClient
import undercroft.client.bodyOrThrow
import undercroft.client.model.PropertyReport
import undercroft.client.model.Severity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class ReportRepositoryTest {
    private val clock = FixedClock()

    // --- Streams that end with a summary ---

    @Test
    fun aCompleteStreamEndsWithTheReportInCardIdOrder() =
        runTest {
            val report = fetchReport(Fixtures.POSTCODE, Fixtures.UPRN)
            streamFixture(Fixtures.Streams.COMPLETE) {
                val (streaming, end) = awaitEnd()
                // A stream that succeeds delivers every card: one Streaming state each.
                assertEquals(10, streaming.size)
                assertEquals((1..10).toList(), streaming.map { it.cardsById.size })
                // While streaming, cards are in arrival order, which isn't the report's.
                assertNotEquals(report.cards.map { it.id }, streaming.last().cards.map { it.id })
                val complete = assertIs<ReportState.Complete>(end)
                assertEquals(report.cards, complete.cards)
                assertEquals(complete.summary.cardIds, complete.cards.map { it.id })
                assertEquals(report.summary, complete.summary.summary)
            }
        }

    @Test
    fun keepAlivesAreIgnored() =
        runTest {
            val report = fetchReport(Fixtures.POSTCODE, Fixtures.UPRN)
            streamFixture(Fixtures.Streams.KEEP_ALIVES) {
                val (streaming, end) = awaitEnd()
                assertEquals(10, streaming.size)
                assertEquals(report.cards, assertIs<ReportState.Complete>(end).cards)
            }
        }

    @Test
    fun aCardSentAgainReplacesTheFirstInPlace() =
        runTest {
            val report = fetchReport(Fixtures.POSTCODE)
            streamFixture(Fixtures.Streams.DUPLICATE_ID) {
                val (streaming, end) = awaitEnd()
                val crime = streaming.map { it.cardsById["crime.street"]?.severity }
                assertEquals(Severity.UNAVAILABLE, crime.first { it != null })
                assertEquals(Severity.INFO, crime.last())
                // The replacement keeps the id's first position, and the id is never doubled.
                val first =
                    streaming.first { "crime.street" in it.cardsById }.cards.indexOfFirst { it.id == "crime.street" }
                assertEquals(first, streaming.last().cards.indexOfFirst { it.id == "crime.street" })
                assertEquals(5, streaming.size)
                assertEquals(4, streaming.last().cardsById.size)
                assertEquals(report.cards, assertIs<ReportState.Complete>(end).cards)
            }
        }

    @Test
    fun unknownEventsAreSkipped() =
        runTest {
            val report = fetchReport(Fixtures.POSTCODE)
            streamFixture(Fixtures.Streams.UNKNOWN_EVENT) {
                val (streaming, end) = awaitEnd()
                assertEquals(4, streaming.size)
                assertEquals(report.cards, assertIs<ReportState.Complete>(end).cards)
            }
        }

    @Test
    fun aCardWithUnknownValuesIsKeptAsUnrecognised() =
        runTest {
            streamFixture(Fixtures.Streams.UNKNOWN_ENUM) {
                val (_, end) = awaitEnd()
                val complete = assertIs<ReportState.Complete>(end)
                assertEquals(complete.summary.cardIds, complete.cards.map { it.id })
                val future = complete.cards.single { it.id == "future.check" }
                assertEquals(Severity.UNRECOGNISED, future.severity)
            }
        }

    // --- Streams that fail after starting ---

    @Test
    fun anErrorEventFailsTheReport() =
        runTest {
            streamFixture(Fixtures.Streams.ERROR_EVENT) {
                // How many cards arrive first depends on timing; a failed report discards them.
                val (_, end) = awaitEnd()
                assertEquals(ReportState.Failed(Generic(Generic.Reason.SERVER, "internal")), end)
            }
        }

    @Test
    fun aConnectionDroppedMidStreamFailsTheReport() =
        runTest {
            streamFixture(Fixtures.Streams.CUT_OFF) {
                val (_, end) = awaitEnd()
                assertEquals(ReportState.Failed(Generic(Generic.Reason.NETWORK)), end)
            }
        }

    @Test
    fun aConnectionThatFailsBeforeTheStreamFailsTheReport() =
        runTest {
            val engine = MockEngine { throw IOException("connection refused") }
            repository(UndercroftClient(Fixtures.BASE_URL, Fixtures.API_KEY, engine)).stream(Fixtures.POSTCODE).test {
                assertEquals(ReportState.Failed(Generic(Generic.Reason.NETWORK)), awaitItem())
                awaitComplete()
            }
        }

    @Test
    fun anAnswerThatIsNotAStreamFailsTheReport() =
        runTest {
            val api =
                FixtureApi(defaults = false) {
                    route(HttpMethod.Get, "/v1/report/stream", FixtureResponse.json(Fixtures.Reports.ENGLAND_CENTROID))
                }
            repository(api.client()).stream(Fixtures.POSTCODE).test {
                assertEquals(ReportState.Failed(Generic(Generic.Reason.UNEXPECTED_RESPONSE)), awaitItem())
                awaitComplete()
            }
        }

    // --- Refusals before the stream ---

    @Test
    fun everyProblemBeforeTheStreamFailsTheReport() =
        runTest {
            val slugs =
                Fixtures.paths.filter { it.startsWith("problems/") }.map { it.removeSurrounding("problems/", ".json") }
            assertTrue(slugs.isNotEmpty())
            for (slug in slugs) {
                val api =
                    FixtureApi(defaults = false) {
                        problem(HttpMethod.Get, "/v1/report/stream", slug, retryAfterSeconds = 30)
                    }
                repository(api.client()).stream(Fixtures.POSTCODE).test {
                    val error = assertIs<ReportState.Failed>(awaitItem(), slug).error
                    assertEquals(slug, error.slug(), slug)
                    if (error is UiError.TryLater) {
                        assertEquals(30.seconds, error.retryAfter, slug)
                        assertEquals(clock.now + 30.seconds, error.retryAt, slug)
                    }
                    awaitComplete()
                }
            }
        }

    @Test
    fun anUnknownPostcodeIsRefusedBeforeTheStream() =
        runTest {
            repository(FixtureApi().client()).stream(Fixtures.POSTCODE_NOT_FOUND).test {
                val failed = ReportState.Failed(UiError.InvalidQuery(UiError.InvalidQuery.Reason.POSTCODE_NOT_FOUND))
                assertEquals(failed, awaitItem())
                awaitComplete()
            }
        }

    @Test
    fun noKeyIsAKeyRefusal() =
        runTest {
            repository(FixtureApi().client(apiKey = null)).stream(Fixtures.POSTCODE, Fixtures.UPRN).test {
                assertEquals(ReportState.Failed(UiError.KeyRefused), awaitItem())
                awaitComplete()
            }
        }

    // --- The summary against the cards ---

    @Test
    fun aCardNotInCardIdsIsLeftOut() =
        runTest {
            val (cards, summary) = completeEvents()
            val stray = cards.first().card.copy(id = "stray.card")
            val events = cards + ReportStreamEvent.Card(stray) + summary
            fakeRepository(events.asFlow()).stream(Fixtures.POSTCODE).test {
                val (streaming, end) = awaitEnd()
                assertTrue("stray.card" in streaming.last().cardsById, "shown while streaming")
                val complete = assertIs<ReportState.Complete>(end)
                assertEquals(summary.summary.cardIds, complete.cards.map { it.id })
            }
        }

    @Test
    fun aCardIdWithNoCardFailsTheReport() =
        runTest {
            val (cards, summary) = completeEvents()
            val events = cards.drop(1) + summary
            fakeRepository(events.asFlow()).stream(Fixtures.POSTCODE).test {
                val (_, end) = awaitEnd()
                assertEquals(ReportState.Failed(Generic(Generic.Reason.INCOMPLETE_REPORT)), end)
            }
        }

    @Test
    fun aStreamThatEndsWithoutASummaryFailsTheReport() =
        runTest {
            val (cards, _) = completeEvents()
            fakeRepository(cards.asFlow()).stream(Fixtures.POSTCODE).test {
                val (streaming, end) = awaitEnd()
                assertEquals(cards.size, streaming.size)
                assertEquals(ReportState.Failed(Generic(Generic.Reason.INCOMPLETE_REPORT)), end)
            }
        }

    // --- Cancellation ---

    @Test
    fun cancellingTheCollectorCancelsTheRequest() =
        runTest {
            val firstCard = Fixtures.text(Fixtures.Streams.COMPLETE).substringBefore("\n\n") + "\n\n"
            val body = ByteChannel(autoFlush = true)
            val engine =
                MockEngine {
                    // One card, then the connection stays open, as while sources run.
                    body.writeStringUtf8(firstCard)
                    respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "text/event-stream"))
                }
            repository(UndercroftClient(Fixtures.BASE_URL, Fixtures.API_KEY, engine)).stream(Fixtures.POSTCODE).test {
                assertEquals(1, assertIs<ReportState.Streaming>(awaitItem()).cardsById.size)
                assertFalse(body.isClosedForWrite, "the request is still open")
                cancelAndIgnoreRemainingEvents()
            }
            // Ktor cancels the response it was reading: the server sees the connection close.
            eventually { body.isClosedForWrite }
            // Closed with a cause: cancelled, not ended. (ClosedByteChannelException on the JVM, a
            // CancellationException on iOS.)
            assertNotNull(body.closedCause, "cancelled, not ended")
            assertEquals(1, engine.requestHistory.size)
            engine.close()
        }

    // --- Helpers ---

    private fun repository(client: UndercroftClient) = StreamingReportRepository(client, clock)

    private fun fakeRepository(events: Flow<ReportStreamEvent>) = StreamingReportRepository({ _, _ -> events }, clock)

    private suspend fun streamFixture(
        fixture: String,
        validate: suspend ReceiveTurbine<ReportState>.() -> Unit,
    ) {
        val api = FixtureApi(defaults = false) { stream(postcode = null, fixture = fixture) }
        repository(api.client()).stream(Fixtures.POSTCODE).test(validate = validate)
    }

    /** Every Streaming state, then the one Complete or Failed; then the flow completes. */
    private suspend fun ReceiveTurbine<ReportState>.awaitEnd(): Pair<List<ReportState.Streaming>, ReportState> {
        val streaming = mutableListOf<ReportState.Streaming>()
        while (true) {
            when (val state = awaitItem()) {
                is ReportState.Streaming -> {
                    streaming += state
                }

                else -> {
                    awaitComplete()
                    return streaming to state
                }
            }
        }
    }

    private suspend fun fetchReport(
        postcode: String,
        uprn: String? = null,
    ): PropertyReport =
        FixtureApi()
            .client()
            .reports
            .report(postcode, uprn)
            .bodyOrThrow()

    /** complete.sse's card events and its summary, through the SDK. */
    private suspend fun completeEvents(): Pair<List<ReportStreamEvent.Card>, ReportStreamEvent.Summary> {
        val events = FixtureApi().client().streamReport(Fixtures.POSTCODE, Fixtures.UPRN).toList()
        return events.filterIsInstance<ReportStreamEvent.Card>() to events.last() as ReportStreamEvent.Summary
    }

    /** Waits, in real time, for [condition]: the engine runs on its own threads. */
    private suspend fun eventually(condition: () -> Boolean) =
        withContext(Dispatchers.Default) {
            withTimeout(5.seconds) { while (!condition()) delay(10) }
        }

    private fun UiError.slug(): String? =
        when (this) {
            is UiError.InvalidQuery -> reason.slug
            is UiError.TryLater -> reason.slug
            UiError.NoKey -> null
            UiError.KeyRefused -> "unauthorized"
            UiError.SavedReportNotFound -> "saved-report-not-found"
            is Generic -> slug
        }
}
