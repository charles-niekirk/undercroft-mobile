package live.undercroft.core.settings

import io.ktor.http.URLProtocol
import io.ktor.http.Url

/**
 * Which API base URLs Settings accepts. HTTPS anywhere; plain HTTP only to
 * [cleartextHosts], which a debug build sets to its local hosts and a release build leaves
 * empty. The platform enforces the same rule underneath (Android's network security
 * config, iOS's App Transport Security), so this check only gives a clear message first.
 */
class BaseUrlPolicy(
    val cleartextHosts: Set<String> = emptySet(),
) {
    /** Checks [text] and, if it is acceptable, normalises it (trimmed, no trailing `/`). */
    fun check(text: String): BaseUrlCheck {
        val trimmed = text.trim().trimEnd('/')
        val url =
            runCatching { Url(trimmed) }
                .getOrNull()
                ?.takeIf { trimmed.contains("://") && it.host.isNotEmpty() }
                ?: return BaseUrlCheck.Invalid(BaseUrlProblem.NOT_A_URL)
        return when {
            url.user != null ||
                url.parameters.entries().isNotEmpty() ||
                url.fragment.isNotEmpty() -> BaseUrlCheck.Invalid(BaseUrlProblem.NOT_A_URL)

            url.protocol == URLProtocol.HTTPS -> BaseUrlCheck.Valid(trimmed)

            url.protocol == URLProtocol.HTTP && url.host in cleartextHosts -> BaseUrlCheck.Valid(trimmed)

            url.protocol == URLProtocol.HTTP -> BaseUrlCheck.Invalid(BaseUrlProblem.CLEARTEXT_NOT_ALLOWED)

            else -> BaseUrlCheck.Invalid(BaseUrlProblem.NOT_A_URL)
        }
    }

    companion object {
        /** The public API. */
        const val DEFAULT_BASE_URL = "https://api.undercroft.live"

        /** The hosts a debug build on Android may reach over plain HTTP: this device, and the emulator's host. */
        val ANDROID_DEBUG_CLEARTEXT_HOSTS = setOf("localhost", "10.0.2.2")

        /** The host a debug build on iOS may reach over plain HTTP: the simulator's Mac. */
        val IOS_DEBUG_CLEARTEXT_HOSTS = setOf("localhost")
    }
}

sealed interface BaseUrlCheck {
    /** [url] is the normalised URL to save. */
    data class Valid(
        val url: String,
    ) : BaseUrlCheck

    data class Invalid(
        val problem: BaseUrlProblem,
    ) : BaseUrlCheck
}

enum class BaseUrlProblem {
    /** Not an absolute `http(s)://host` URL, or it has a query, fragment or user info. */
    NOT_A_URL,

    /** Plain HTTP to a host this build may not reach without TLS. */
    CLEARTEXT_NOT_ALLOWED,
}
