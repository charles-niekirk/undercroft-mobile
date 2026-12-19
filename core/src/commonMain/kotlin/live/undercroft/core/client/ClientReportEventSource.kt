package live.undercroft.core.client

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import live.undercroft.core.report.ReportEventSource
import undercroft.client.ReportStreamEvent

/** Thrown when a request needs the API key and none is saved. It maps to `UiError.NoKey`. */
class NoKeyException : IllegalStateException("No API key is saved")

/**
 * A [ReportEventSource] over [clients]'s current client: the SDK's `streamReport`.
 *
 * Each stream reads the client when it is collected, never earlier, so a key or base URL
 * changed in Settings applies to the next report. While the saved key is still being read
 * ([ClientState.Loading]) it waits; with no key it fails with [NoKeyException] and makes no
 * request.
 */
class ClientReportEventSource(
    private val clients: ClientProvider,
) : ReportEventSource {
    override fun streamReport(
        postcode: String,
        uprn: String?,
    ): Flow<ReportStreamEvent> =
        flow {
            val ready =
                when (val state = clients.state.first { it != ClientState.Loading }) {
                    is ClientState.Ready -> state
                    else -> throw NoKeyException()
                }
            emitAll(ready.client.streamReport(postcode, uprn))
        }
}
