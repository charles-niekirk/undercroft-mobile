package live.undercroft.app.report

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.serialization.json.Json
import live.undercroft.core.report.ReportRepository
import live.undercroft.core.report.ReportState
import live.undercroft.core.saved.ReportSaver
import live.undercroft.core.saved.SaveResult
import live.undercroft.core.saved.SavedReportRef
import live.undercroft.designsystem.attribution.LogoLoader
import undercroft.client.model.CatchCard
import undercroft.client.model.Category
import undercroft.client.model.Provenance
import undercroft.client.model.ReportSummary
import undercroft.client.model.Severity
import undercroft.client.model.SourceId
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/**
 * A [ReportRepository] the test drives: each [stream] call opens a channel the test sends
 * states into with [emit] and ends with [end]. It records each call, and whether its
 * collection ended (completed or was cancelled).
 */
internal class FakeReportRepository : ReportRepository {
    class Call(
        val postcode: String,
        val uprn: String?,
    ) {
        val states = Channel<ReportState>(Channel.UNLIMITED)
        var ended = false
    }

    val calls = mutableListOf<Call>()
    val last: Call get() = calls.last()

    override fun stream(
        postcode: String,
        uprn: String?,
    ): Flow<ReportState> {
        val call = Call(postcode, uprn)
        calls += call
        return call.states.consumeAsFlow().onCompletion { call.ended = true }
    }

    fun emit(state: ReportState) {
        last.states.trySend(state)
    }

    /** Emits [state] and ends the stream, as the repository does after `Complete` or `Failed`. */
    fun end(state: ReportState) {
        emit(state)
        last.states.close()
    }
}

/** A clock that moves with the test's virtual time, so `delay` and `now()` agree. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class SchedulerClock(
    private val scheduler: TestCoroutineScheduler,
    private val start: Instant = Instant.parse("2026-12-18T09:00:00Z"),
) : Clock {
    override fun now(): Instant = start + scheduler.currentTime.milliseconds
}

internal val NoLogo = LogoLoader { null }

/** Fictional cards and summaries, in the API's shapes. */
internal object TestReports {
    fun card(
        id: String,
        category: Category,
        severity: Severity = Severity.INFO,
    ) = CatchCard(
        category = category,
        caveats = listOf("A caveat."),
        id = id,
        provenance =
            Provenance(
                cached = false,
                licence = "OGL-UK-3.0",
                sourceDataset = "A dataset",
                sourceId = SourceId.PLANNING_DATA,
                sourceUrl = "https://example.invalid/",
                stale = false,
            ),
        severity = severity,
        summary = "A summary.",
        title = id,
    )

    /**
     * A summary listing [cards]. Decoded from JSON, as the app receives it: the model's
     * `generated_at` is the SDK's deprecated `kotlinx.datetime.Instant`.
     */
    fun summary(cards: List<CatchCard>): ReportSummary =
        Json.decodeFromString(
            ReportSummary.serializer(),
            """
            {
              "query": {"postcode": "ZZ1 1ZZ"},
              "precision": "POSTCODE_CENTROID_ONLY",
              "coordinates": {"wgs84": {"latitude": 51.5, "longitude": -1.5}},
              "jurisdiction": {"country": "ENGLAND", "unsupported_sources": []},
              "generated_at": "2026-12-11T09:30:00Z",
              "summary": {"red": 0, "amber": 0, "info": ${cards.size}, "clear": 0, "unavailable": 0},
              "attributions": [{"text": "Contains fictional data."}],
              "card_ids": [${cards.joinToString { "\"${it.id}\"" }}]
            }
            """.trimIndent(),
        )
}

/** A [ReportSaver] the test drives: each save waits for [finish]. It records the calls. */
internal class FakeReportSaver : ReportSaver {
    class Call(
        val postcode: String,
        val uprn: String?,
    ) {
        val result = CompletableDeferred<SaveResult>()
        var cancelled = false
    }

    val calls = mutableListOf<Call>()
    val last: Call get() = calls.last()

    override suspend fun save(
        postcode: String,
        uprn: String?,
    ): SaveResult {
        val call = Call(postcode, uprn)
        calls += call
        return try {
            call.result.await()
        } catch (e: CancellationException) {
            call.cancelled = true
            throw e
        }
    }

    fun finish(result: SaveResult) {
        last.result.complete(result)
    }
}

internal val SAVED_REF =
    SavedReportRef(
        id = "rpt_0f1e2d3c4b5a69788796a5b4c3d2e1f00f1e2d3c4b5a6978",
        postcode = "ZZ1 1ZZ",
        uprn = "900000000001",
        savedAt = Instant.parse("2026-12-11T09:30:01Z"),
        expiresAt = Instant.parse("2026-12-25T09:30:00Z"),
    )
