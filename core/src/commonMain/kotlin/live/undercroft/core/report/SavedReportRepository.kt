package live.undercroft.core.report

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import live.undercroft.core.client.ClientProvider
import live.undercroft.core.client.ClientState
import live.undercroft.core.client.NoKeyException
import live.undercroft.core.error.UiError
import live.undercroft.core.error.toUiError
import undercroft.client.bodyOrThrow
import undercroft.client.model.CatchCard
import undercroft.client.model.PropertyReport
import undercroft.client.model.ReportSummary
import kotlin.time.Clock
import kotlin.time.Instant

/** Opens saved reports. */
fun interface SavedReportRepository {
    /**
     * Fetches the saved report [id] (`rpt_…`) from `GET /v1/reports/{id}`.
     *
     * Never throws for a failed fetch: a failure is [SavedReportState.Failed], and an id that
     * has expired or never existed is `Failed(UiError.SavedReportNotFound)`. Cancelling the
     * caller cancels the request.
     */
    suspend fun open(id: String): SavedReportState
}

/** The outcome of opening a saved report. */
sealed interface SavedReportState {
    /**
     * The report as it was saved, whole: its [summary] and every card in [cards], in the
     * order the API saved them. Kept in memory only, never written to the device.
     *
     * @property savedAt When it was saved.
     * @property expiresAt When it is gone from the API.
     */
    class Loaded(
        val id: String,
        val savedAt: Instant,
        val expiresAt: Instant,
        val summary: ReportSummary,
        val cards: List<CatchCard>,
    ) : SavedReportState

    data class Failed(
        val error: UiError,
    ) : SavedReportState
}

/**
 * A [SavedReportRepository] over [clients]'s current client.
 *
 * Reads the client when [open] is called, never earlier, so a key or base URL changed in
 * Settings applies to the next fetch. While the saved key is still being read it waits; with
 * no key it fails with [UiError.NoKey] and makes no request.
 *
 * @param clock Dates a [UiError.TryLater]'s countdown.
 */
class ClientSavedReportRepository(
    private val clients: ClientProvider,
    private val clock: Clock = Clock.System,
) : SavedReportRepository {
    override suspend fun open(id: String): SavedReportState =
        try {
            val ready =
                when (val state = clients.state.first { it != ClientState.Loading }) {
                    is ClientState.Ready -> state
                    else -> throw NoKeyException()
                }
            val saved =
                ready.client.reports
                    .fetch(id)
                    .bodyOrThrow()
            SavedReportState.Loaded(
                id = saved.id,
                // Through the text form: the SDK's models use kotlinx-datetime's deprecated Instant.
                savedAt = Instant.parse(saved.savedAt.toString()),
                expiresAt = Instant.parse(saved.expiresAt.toString()),
                summary = saved.report.toSummary(),
                cards = saved.report.cards,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (cause: Exception) {
            SavedReportState.Failed(cause.toUiError(clock))
        }
}

/** The saved report's header, in the shape a streamed report's summary has. */
private fun PropertyReport.toSummary(): ReportSummary =
    ReportSummary(
        attributions = attributions,
        cardIds = cards.map { it.id }.distinct(),
        coordinates = coordinates,
        generatedAt = generatedAt,
        jurisdiction = jurisdiction,
        precision = precision,
        query = query,
        summary = summary,
        precisionNote = precisionNote,
    )
