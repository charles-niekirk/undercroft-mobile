package live.undercroft.core.saved

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import live.undercroft.core.client.ClientProvider
import live.undercroft.core.client.ClientState
import live.undercroft.core.client.NoKeyException
import live.undercroft.core.error.UiError
import live.undercroft.core.error.toUiError
import undercroft.client.bodyOrThrow
import undercroft.client.model.ReportQuery
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * What the app keeps of a saved report: where to find it again, never what it says.
 *
 * The `POST /v1/reports` answer holds the whole report. [ReportSaver] drops it and returns
 * only this, so no report body is held (CLAUDE.md rule 9). The [id] is the key to the
 * report: anyone with it and an API key can open it, so it is never logged.
 *
 * @property postcode The postcode that was saved, as sent.
 * @property uprn The UPRN that was saved, as a string, or `null` for the postcode's centre.
 */
data class SavedReportRef(
    val id: String,
    val postcode: String,
    val uprn: String?,
    val savedAt: Instant,
    val expiresAt: Instant,
)

/** Saves a report on the API, to share or open again until it expires. */
interface ReportSaver {
    /** `POST /v1/reports` for [postcode] and [uprn]. Makes one request, with no retry. */
    suspend fun save(
        postcode: String,
        uprn: String?,
    ): SaveResult
}

/** How a save ended. */
sealed interface SaveResult {
    data class Saved(
        val report: SavedReportRef,
    ) : SaveResult

    /**
     * Nothing was saved. `report-expiring` and `saved-report-limit` arrive as
     * [UiError.TryLater] with the API's `Retry-After`, like any other.
     */
    data class Failed(
        val error: UiError,
    ) : SaveResult
}

/**
 * Saves through the SDK, on [clients]'s current client, read when the save is made so a
 * key or base URL changed in Settings applies. While the saved key is still being read it
 * waits; with no key it makes no request and fails with [UiError.NoKey].
 *
 * @param clock Dates a `Retry-After` countdown ([UiError.TryLater.retryAt]).
 */
class ApiReportSaver(
    private val clients: ClientProvider,
    private val clock: Clock = Clock.System,
) : ReportSaver {
    override suspend fun save(
        postcode: String,
        uprn: String?,
    ): SaveResult =
        try {
            val ready =
                when (val state = clients.state.first { it != ClientState.Loading }) {
                    is ClientState.Ready -> state
                    else -> throw NoKeyException()
                }
            val saved =
                ready.client.reports
                    .save(ReportQuery(postcode = postcode, uprn = uprn))
                    .bodyOrThrow()
            SaveResult.Saved(
                SavedReportRef(
                    id = saved.id,
                    postcode = postcode,
                    uprn = uprn,
                    savedAt = saved.savedAt,
                    expiresAt = saved.expiresAt,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: UnsupportedOperationException) {
            // Ktor's NoTransformationFoundException: a 2xx whose body isn't JSON, such as a proxy's page.
            SaveResult.Failed(UiError.Generic(UiError.Generic.Reason.UNEXPECTED_RESPONSE))
        } catch (e: Exception) {
            SaveResult.Failed(e.toUiError(clock))
        }
}
