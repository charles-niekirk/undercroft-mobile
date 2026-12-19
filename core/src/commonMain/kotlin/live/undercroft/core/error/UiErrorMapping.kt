package live.undercroft.core.error

import kotlinx.serialization.SerializationException
import live.undercroft.core.client.NoKeyException
import undercroft.client.IncompleteStreamException
import undercroft.client.SseLimitException
import undercroft.client.UndercroftException
import undercroft.client.UnexpectedResponseException
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

/**
 * What the app shows for this failure of an API call.
 *
 * An [UndercroftException] maps by its problem's slug, never its title. Any other
 * exception is a generic failure: a dropped connection is [UiError.Generic.Reason.NETWORK].
 * [clock] dates a [UiError.TryLater]'s countdown.
 *
 * Never call this on a `CancellationException` from the caller's own cancellation: that
 * is not a failure, and must be rethrown.
 */
fun Throwable.toUiError(clock: Clock): UiError =
    when (this) {
        is UndercroftException -> {
            toUiError(clock)
        }

        is NoKeyException -> {
            UiError.NoKey
        }

        is IncompleteStreamException -> {
            UiError.Generic(UiError.Generic.Reason.INCOMPLETE_REPORT)
        }

        is UnexpectedResponseException, is SseLimitException, is SerializationException -> {
            UiError.Generic(UiError.Generic.Reason.UNEXPECTED_RESPONSE)
        }

        // A dropped connection: the engine's I/O exception (an EOFException for a stream cut
        // mid-line), or its own failures (timeouts, TLS), which are not all IOExceptions.
        else -> {
            UiError.Generic(UiError.Generic.Reason.NETWORK)
        }
    }

private fun UndercroftException.toUiError(clock: Clock): UiError {
    val slug = slug
    if (slug == null) {
        // No problem body: something in front of the API answered.
        return if (status == UNAUTHORIZED) {
            UiError.KeyRefused
        } else {
            UiError.Generic(UiError.Generic.Reason.UNEXPECTED_RESPONSE)
        }
    }
    UiError.InvalidQuery.Reason.entries
        .firstOrNull { it.slug == slug }
        ?.let { return UiError.InvalidQuery(it) }
    UiError.TryLater.Reason.entries.firstOrNull { it.slug == slug }?.let { reason ->
        val retryAfter = retryAfterSeconds?.takeIf { it >= 0 }?.seconds
        return UiError.TryLater(reason, retryAfter, retryAfter?.let { clock.now() + it })
    }
    return when (slug) {
        "unauthorized" -> UiError.KeyRefused
        "saved-report-not-found" -> UiError.SavedReportNotFound
        "timeout" -> UiError.Generic(UiError.Generic.Reason.TIMEOUT, slug)
        else -> UiError.Generic(UiError.Generic.Reason.SERVER, slug)
    }
}

private const val UNAUTHORIZED = 401
