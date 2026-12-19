package live.undercroft.core.error

import kotlin.time.Duration
import kotlin.time.Instant

/**
 * A failure, as the app shows it: what went wrong and what the user can do next.
 *
 * Built from a problem's `slug` (never its title) by [toUiError], per ARCHITECTURE.md's
 * "Errors" table. It holds no user-facing text: the screens pick their strings from the
 * case and its reason. There are no automatic retries.
 */
sealed interface UiError {
    /** What the screen offers the user. */
    val action: Action

    enum class Action {
        /** Edit the postcode (or UPRN) and ask again. */
        EDIT_QUERY,

        /** Go to Settings to fix the API key. */
        OPEN_SETTINGS,

        /** Ask again; for [TryLater], only once its countdown ends. */
        RETRY,

        /** Nothing to do. */
        NONE,
    }

    /** The query was refused: shown on the postcode field. */
    data class InvalidQuery(
        val reason: Reason,
    ) : UiError {
        override val action: Action get() = Action.EDIT_QUERY

        enum class Reason(
            val slug: String,
        ) {
            INVALID_POSTCODE("invalid-postcode"),
            POSTCODE_NOT_FOUND("postcode-not-found"),
            UNSUPPORTED_TERRITORY("unsupported-territory"),
            INVALID_UPRN("invalid-uprn"),
        }
    }

    /** No API key is saved, so no request was made. */
    data object NoKey : UiError {
        override val action: Action get() = Action.OPEN_SETTINGS
    }

    /** `unauthorized`: "Your API key was refused". */
    data object KeyRefused : UiError {
        override val action: Action get() = Action.OPEN_SETTINGS
    }

    /**
     * The API asked to be called again later. Retry is enabled once [retryAt] has passed;
     * with no `Retry-After` both are `null`, and Retry is enabled at once.
     *
     * @property retryAfter The `Retry-After` the API sent.
     * @property retryAt When the countdown ends: [retryAfter] after the failure, by the
     *   repository's `Clock`. Count down against the same clock.
     */
    data class TryLater(
        val reason: Reason,
        val retryAfter: Duration?,
        val retryAt: Instant?,
    ) : UiError {
        override val action: Action get() = Action.RETRY

        enum class Reason(
            val slug: String,
        ) {
            RATE_LIMITED("rate-limited"),
            OVERLOADED("overloaded"),
            NOT_READY("not-ready"),
            GEOCODER_UNAVAILABLE("geocoder-unavailable"),
            REPORT_EXPIRING("report-expiring"),
            SAVED_REPORT_LIMIT("saved-report-limit"),
        }
    }

    /** `saved-report-not-found`: "This saved report has expired, or never existed". */
    data object SavedReportNotFound : UiError {
        override val action: Action get() = Action.NONE
    }

    /**
     * Anything else: a generic failure, with Retry.
     *
     * @property slug The problem's slug, when the API sent one (`timeout`, `internal`, or
     *   one this version does not know). For logs and tests, not for the user.
     */
    data class Generic(
        val reason: Reason,
        val slug: String? = null,
    ) : UiError {
        override val action: Action get() = Action.RETRY

        enum class Reason {
            /** `timeout`. */
            TIMEOUT,

            /** `internal`, an `error` event, or another problem the app has no case for. */
            SERVER,

            /** The connection failed or dropped. */
            NETWORK,

            /** The stream ended without a summary, or its summary named a card never sent. */
            INCOMPLETE_REPORT,

            /** The answer was not what the API sends: a proxy's page, or a body that didn't decode. */
            UNEXPECTED_RESPONSE,
        }
    }
}
