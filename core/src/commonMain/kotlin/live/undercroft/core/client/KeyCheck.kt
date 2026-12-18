package live.undercroft.core.client

import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import undercroft.client.UndercroftException
import undercroft.client.bodyOrThrow

/** What "Check key" found. */
sealed interface KeyCheckResult {
    /** `GET /v1/sources` answered: the key works against this server. */
    data object Accepted : KeyCheckResult

    /** No key is saved, so there was nothing to check. */
    data object NoKey : KeyCheckResult

    /** The server refused the key (401 `unauthorized`): wrong, revoked or for another server. */
    data object Refused : KeyCheckResult

    /** The server is rate limiting or busy (`rate-limited`, `overloaded`). Try again later. */
    data class Busy(
        val retryAfterSeconds: Long?,
    ) : KeyCheckResult

    /** The server couldn't be reached: no network, a wrong base URL, or TLS refused. */
    data object Unreachable : KeyCheckResult

    /** Any other answer, with its HTTP status and problem slug if it had them. */
    data class Failed(
        val status: Int?,
        val slug: String?,
    ) : KeyCheckResult
}

/**
 * Checks the saved key by calling `GET /v1/sources`, the cheapest call that needs one.
 * It makes one request, with no retry.
 */
suspend fun ClientProvider.checkKey(): KeyCheckResult {
    val ready = state.value as? ClientState.Ready ?: return KeyCheckResult.NoKey
    return try {
        ready.client.reports
            .sources()
            .bodyOrThrow()
        KeyCheckResult.Accepted
    } catch (e: CancellationException) {
        throw e
    } catch (e: UndercroftException) {
        when (e.slug) {
            "unauthorized" -> KeyCheckResult.Refused
            "rate-limited", "overloaded" -> KeyCheckResult.Busy(e.retryAfterSeconds)
            else -> if (e.status == UNAUTHORIZED) KeyCheckResult.Refused else KeyCheckResult.Failed(e.status, e.slug)
        }
    } catch (_: IOException) {
        KeyCheckResult.Unreachable
    } catch (_: Exception) {
        KeyCheckResult.Failed(status = null, slug = null)
    }
}

private const val UNAUTHORIZED = 401
