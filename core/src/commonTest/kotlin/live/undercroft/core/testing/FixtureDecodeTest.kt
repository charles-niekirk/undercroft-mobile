package live.undercroft.core.testing

import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import undercroft.client.ReportStreamEvent
import undercroft.client.UndercroftException
import undercroft.client.bodyOrThrow
import undercroft.client.model.CatchCard
import undercroft.client.model.Category
import undercroft.client.model.MatchType
import undercroft.client.model.Precision
import undercroft.client.model.PropertyReport
import undercroft.client.model.ReportQuery
import undercroft.client.model.Severity
import undercroft.client.model.SourceId
import undercroft.client.model.UnavailableReason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Decodes every fixture through the SDK, served by [FixtureApi], and checks each keeps the
 * API's contract. A new fixture fails [everyFixtureIsDecoded] until a case here reads it.
 */
class FixtureDecodeTest {
    private val openDataCaveat = "None recorded in national open data; verify with the local council."

    @Test
    fun everyFixtureIsDecoded() =
        runTest {
            val decoded = mutableSetOf<String>()
            for (path in Fixtures.paths.sorted()) {
                when {
                    path.startsWith("reports/") -> decodeReport(path)
                    path.startsWith("addresses/") -> decodeAddresses(path)
                    path.startsWith("problems/") -> decodeProblem(path)
                    path.startsWith("streams/") -> decodeStream(path)
                    path == Fixtures.SOURCES -> decodeSources()
                    path == Fixtures.SAVED_REPORT -> decodeSavedReport()
                    else -> fail("No decode case for fixtures/$path: add one to FixtureDecodeTest")
                }
                decoded += path
            }
            assertEquals(Fixtures.paths, decoded)
        }

    @Test
    fun theReportsCoverEverySeverityPrecisionAndUnavailableReason() =
        runTest {
            val reports = Fixtures.paths.filter { it.startsWith("reports/") }.map { fetchReport(it) }
            val cards = reports.flatMap { it.cards }
            assertEquals(
                Severity.entries - Severity.UNRECOGNISED,
                cards.map { it.severity }.toSet().sortedBy { it.ordinal },
            )
            assertEquals(
                UnavailableReason.entries - UnavailableReason.UNRECOGNISED,
                cards.mapNotNull { it.unavailableReason }.toSet().sortedBy { it.ordinal },
            )
            assertEquals(
                Precision.entries - Precision.UNRECOGNISED,
                reports.map { it.precision }.toSet().sortedBy { it.ordinal },
            )
            assertTrue(reports.any { it.precisionNote != null })
            assertTrue(cards.any { it.provenance.stale })
        }

    private suspend fun fetchReport(path: String): PropertyReport {
        val api = FixtureApi(defaults = false) { report(postcode = null, fixture = path) }
        return api
            .client()
            .reports
            .report(Fixtures.POSTCODE)
            .bodyOrThrow()
    }

    private suspend fun decodeReport(path: String) {
        val report = fetchReport(path)
        assertReportKeepsTheContract(report, path)
    }

    private fun assertReportKeepsTheContract(
        report: PropertyReport,
        path: String,
    ) {
        assertTrue(report.query.postcode.startsWith("ZZ"), "$path: fictional postcodes only")
        report.query.uprn?.let { assertTrue(it.startsWith("9"), "$path: fictional UPRNs only") }
        assertEquals(
            report.cards.size,
            report.cards
                .map { it.id }
                .toSet()
                .size,
            "$path: card ids are unique",
        )
        val counts = report.cards.groupingBy { it.severity }.eachCount()
        with(report.summary) {
            assertEquals(counts[Severity.RED] ?: 0, red, "$path: red count")
            assertEquals(counts[Severity.AMBER] ?: 0, amber, "$path: amber count")
            assertEquals(counts[Severity.INFO] ?: 0, info, "$path: info count")
            assertEquals(counts[Severity.CLEAR] ?: 0, clear, "$path: clear count")
            assertEquals(counts[Severity.UNAVAILABLE] ?: 0, unavailable, "$path: unavailable count")
        }
        assertEquals(report.cards.sortedBy { it.severity.ordinal }, report.cards, "$path: RED first, UNAVAILABLE last")
        report.cards.forEach { assertCardKeepsTheContract(it, path) }
        assertTrue(report.attributions.isNotEmpty(), "$path: attributions")
        report.precisionNote?.let {
            assertEquals(Precision.POSTCODE_CENTROID_ONLY, report.precision, "$path: a note means a fallback")
            assertNotNull(report.query.uprn, "$path: a note means a UPRN was asked for")
        }
        val englandOnly = report.jurisdiction.bannerMessage == null
        assertEquals(englandOnly, report.jurisdiction.country.name == "ENGLAND", "$path: banners outside England")
    }

    private fun assertCardKeepsTheContract(
        card: CatchCard,
        path: String,
    ) {
        val where = "$path ${card.id}"
        assertTrue(card.severity != Severity.UNRECOGNISED, "$where: known severity")
        assertEquals(
            card.severity == Severity.UNAVAILABLE,
            card.unavailableReason != null,
            "$where: reason iff UNAVAILABLE",
        )
        if (card.severity == Severity.CLEAR) assertTrue(openDataCaveat in card.caveats, "$where: CLEAR has the caveat")
        if (card.provenance.stale) assertTrue(card.provenance.cached, "$where: stale implies cached")
        if (card.severity == Severity.UNAVAILABLE) {
            assertNull(card.provenance.matchType, "$where: no match type when not checked")
        } else {
            assertNotNull(card.provenance.matchType, "$where: how it matched")
            assertNotNull(card.provenance.retrievedAt, "$where: when it was fetched")
        }
    }

    private suspend fun decodeAddresses(path: String) {
        val api = FixtureApi(defaults = false) { addresses(Fixtures.POSTCODE, path) }
        val list =
            api
                .client()
                .reports
                .addresses(Fixtures.POSTCODE)
                .bodyOrThrow()
        assertTrue(list.postcode.startsWith("ZZ"), path)
        list.addresses.forEach { entry -> entry.uprn?.let { assertTrue(it.startsWith("9"), "$path: fictional UPRNs") } }
        val anyAddressLines = list.addresses.any { !it.address.isNullOrEmpty() }
        assertEquals(anyAddressLines, list.addressNotice != null, "$path: the EPC notice goes with address lines")
        assertTrue(list.sources.isNotEmpty(), path)
    }

    private suspend fun decodeSources() {
        val list =
            FixtureApi()
                .client()
                .reports
                .sources()
                .bodyOrThrow()
        assertEquals(SourceId.POSTCODES_IO, list.sources.first().id, "the geocoder is listed first")
        assertTrue(list.sources.any { it.circuit == null }, "a source with no circuit")
    }

    private suspend fun decodeSavedReport() {
        val api = FixtureApi()
        val saved =
            api
                .client()
                .reports
                .save(ReportQuery(Fixtures.POSTCODE, Fixtures.UPRN))
                .bodyOrThrow()
        val fetched =
            api
                .client()
                .reports
                .fetch(saved.id)
                .bodyOrThrow()
        assertEquals(saved, fetched)
        assertTrue(saved.id.matches(Regex("rpt_[0-9a-f]{48}")), "rpt_ and 48 hex digits")
        assertTrue(saved.expiresAt > saved.savedAt)
        assertReportKeepsTheContract(saved.report, Fixtures.SAVED_REPORT)
    }

    private suspend fun decodeProblem(path: String) {
        val slug = path.removePrefix("problems/").removeSuffix(".json")
        val status =
            Json
                .parseToJsonElement(Fixtures.text(path))
                .jsonObject["status"]!!
                .jsonPrimitive.int
        val api = FixtureApi(defaults = false) { problem(HttpMethod.Get, "/v1/sources", slug, retryAfterSeconds = 7) }
        val error =
            assertFailsWith<UndercroftException>(path) {
                api
                    .client()
                    .reports
                    .sources()
                    .bodyOrThrow()
            }
        assertEquals(slug, error.slug, path)
        assertEquals(status, error.status, path)
        assertEquals(status, error.problem?.status, path)
        assertEquals(7L, error.retryAfterSeconds, path)
    }

    private suspend fun decodeStream(path: String) {
        val api = FixtureApi(defaults = false) { stream(postcode = null, fixture = path) }
        val events = mutableListOf<ReportStreamEvent>()
        val error =
            runCatching { api.client().streamReport(Fixtures.POSTCODE).collect { events += it } }.exceptionOrNull()
        val cards = events.filterIsInstance<ReportStreamEvent.Card>().map { it.card }
        val summary = events.filterIsInstance<ReportStreamEvent.Summary>().singleOrNull()?.summary
        if (summary != null) assertIs<ReportStreamEvent.Summary>(events.last(), "$path: the summary comes last")

        when (path) {
            Fixtures.Streams.COMPLETE, Fixtures.Streams.KEEP_ALIVES -> {
                assertNull(error, path)
                assertStreamIsTheReport(events, Fixtures.Reports.ENGLAND_BUILDING, path)
            }

            Fixtures.Streams.DUPLICATE_ID -> {
                assertNull(error, path)
                assertEquals(2, cards.count { it.id == "crime.street" }, path)
                assertStreamIsTheReport(events, Fixtures.Reports.ENGLAND_CENTROID, path)
            }

            Fixtures.Streams.UNKNOWN_EVENT -> {
                assertNull(error, path)
                assertStreamIsTheReport(events, Fixtures.Reports.ENGLAND_CENTROID, path)
            }

            Fixtures.Streams.ERROR_EVENT -> {
                assertIs<UndercroftException>(error, path)
                assertEquals("internal", error.slug, path)
                assertTrue(cards.size <= 3, path)
                assertNull(summary, path)
            }

            Fixtures.Streams.CUT_OFF -> {
                // Cut mid-line, as a dropped connection is: the engine's I/O exception, not
                // IncompleteStreamException (which is for a stream that ends between events).
                // How many cards arrive first depends on timing: channelFlow drops what it has
                // buffered when the producer fails. A failed report discards them anyway.
                assertIs<IOException>(error, path)
                assertTrue(cards.size <= 4, "$path: the half-sent card is never delivered")
                assertNull(summary, path)
            }

            Fixtures.Streams.UNKNOWN_ENUM -> {
                assertNull(error, path)
                val future = cards.single { it.id == "future.check" }
                assertEquals(Severity.UNRECOGNISED, future.severity)
                assertEquals(Category.UNRECOGNISED, future.category)
                assertEquals(UnavailableReason.UNRECOGNISED, future.unavailableReason)
                assertEquals(SourceId.UNRECOGNISED, future.provenance.sourceId)
                assertEquals(MatchType.UNRECOGNISED, future.provenance.matchType)
                assertEquals(Precision.UNRECOGNISED, assertNotNull(summary, path).precision)
                assertEquals(summary.cardIds.toSet(), cards.map { it.id }.toSet())
            }

            else -> {
                fail("No decode case for fixtures/$path: add one to FixtureDecodeTest")
            }
        }
    }

    /** The stream's cards, kept last-by-id and put in the summary's order, are the report's. */
    private suspend fun assertStreamIsTheReport(
        events: List<ReportStreamEvent>,
        reportPath: String,
        path: String,
    ) {
        val report = fetchReport(reportPath)
        val byId = linkedMapOf<String, CatchCard>()
        events.filterIsInstance<ReportStreamEvent.Card>().forEach { byId[it.card.id] = it.card }
        val summary = assertIs<ReportStreamEvent.Summary>(events.last(), path).summary
        assertEquals(report.cards.map { it.id }, summary.cardIds, path)
        assertEquals(report.cards, summary.cardIds.map { byId.getValue(it) }, path)
        assertEquals(report.summary, summary.summary, path)
        assertEquals(report.query, summary.query, path)
        assertEquals(report.precision, summary.precision, path)
        assertEquals(report.jurisdiction, summary.jurisdiction, path)
        assertEquals(report.attributions, summary.attributions, path)
        assertEquals(report.generatedAt, summary.generatedAt, path)
    }
}
