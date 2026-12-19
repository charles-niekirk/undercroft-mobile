package live.undercroft.core.error

import kotlinx.io.EOFException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import live.undercroft.core.client.NoKeyException
import live.undercroft.core.error.UiError.Generic
import live.undercroft.core.error.UiError.InvalidQuery
import live.undercroft.core.error.UiError.TryLater
import live.undercroft.core.testing.FixedClock
import live.undercroft.core.testing.Fixtures
import undercroft.client.IncompleteStreamException
import undercroft.client.SseLimitException
import undercroft.client.UndercroftException
import undercroft.client.UnexpectedResponseException
import undercroft.client.model.Problem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.seconds

class UiErrorMappingTest {
    private val clock = FixedClock()

    /** Every problem fixture's slug, and what it maps to with `Retry-After: 30`. */
    private val expected: Map<String, UiError> =
        mapOf(
            "invalid-postcode" to InvalidQuery(InvalidQuery.Reason.INVALID_POSTCODE),
            "postcode-not-found" to InvalidQuery(InvalidQuery.Reason.POSTCODE_NOT_FOUND),
            "unsupported-territory" to InvalidQuery(InvalidQuery.Reason.UNSUPPORTED_TERRITORY),
            "invalid-uprn" to InvalidQuery(InvalidQuery.Reason.INVALID_UPRN),
            "unauthorized" to UiError.KeyRefused,
            "rate-limited" to tryLater(TryLater.Reason.RATE_LIMITED),
            "overloaded" to tryLater(TryLater.Reason.OVERLOADED),
            "not-ready" to tryLater(TryLater.Reason.NOT_READY),
            "geocoder-unavailable" to tryLater(TryLater.Reason.GEOCODER_UNAVAILABLE),
            "report-expiring" to tryLater(TryLater.Reason.REPORT_EXPIRING),
            "saved-report-limit" to tryLater(TryLater.Reason.SAVED_REPORT_LIMIT),
            "saved-report-not-found" to UiError.SavedReportNotFound,
            "timeout" to Generic(Generic.Reason.TIMEOUT, "timeout"),
            "internal" to Generic(Generic.Reason.SERVER, "internal"),
            "invalid-body" to Generic(Generic.Reason.SERVER, "invalid-body"),
            "method-not-allowed" to Generic(Generic.Reason.SERVER, "method-not-allowed"),
            "route-not-found" to Generic(Generic.Reason.SERVER, "route-not-found"),
        )

    private fun tryLater(reason: TryLater.Reason) = TryLater(reason, 30.seconds, clock.now + 30.seconds)

    @Test
    fun everyProblemFixtureMapsBySlug() {
        val slugs =
            Fixtures.paths.filter { it.startsWith("problems/") }.map { it.removeSurrounding("problems/", ".json") }
        assertEquals(slugs.toSet(), expected.keys, "a case for every problem fixture")
        for (slug in slugs) {
            val problem = Json.decodeFromString(Problem.serializer(), Fixtures.text(Fixtures.problem(slug)))
            val error = UndercroftException(problem.status, problem, retryAfterSeconds = 30)
            assertEquals(expected.getValue(slug), error.toUiError(clock), slug)
        }
    }

    @Test
    fun theActionFollowsTheTable() {
        assertEquals(UiError.Action.EDIT_QUERY, expected.getValue("invalid-postcode").action)
        assertEquals(UiError.Action.OPEN_SETTINGS, expected.getValue("unauthorized").action)
        assertEquals(UiError.Action.RETRY, expected.getValue("rate-limited").action)
        assertEquals(UiError.Action.NONE, expected.getValue("saved-report-not-found").action)
        assertEquals(UiError.Action.RETRY, expected.getValue("internal").action)
    }

    @Test
    fun aCountdownWithoutRetryAfterEndsAtOnce() {
        val problem = Problem(status = 429, title = "Rate limited", type = "urn:undercroft:problem:rate-limited")
        assertEquals(
            TryLater(TryLater.Reason.RATE_LIMITED, retryAfter = null, retryAt = null),
            UndercroftException(429, problem, retryAfterSeconds = null).toUiError(clock),
        )
    }

    @Test
    fun noSavedKeySendsTheUserToSettings() {
        assertEquals(UiError.NoKey, NoKeyException().toUiError(clock))
        assertEquals(UiError.Action.OPEN_SETTINGS, UiError.NoKey.action)
    }

    @Test
    fun aRefusalWithNoProblemBodyMapsByStatus() {
        assertEquals(UiError.KeyRefused, UndercroftException(401).toUiError(clock))
        assertEquals(Generic(Generic.Reason.UNEXPECTED_RESPONSE), UndercroftException(502).toUiError(clock))
    }

    @Test
    fun otherFailuresAreGeneric() {
        assertEquals(Generic(Generic.Reason.INCOMPLETE_REPORT), IncompleteStreamException().toUiError(clock))
        assertEquals(
            Generic(Generic.Reason.UNEXPECTED_RESPONSE),
            UnexpectedResponseException("text/html").toUiError(clock),
        )
        assertEquals(Generic(Generic.Reason.UNEXPECTED_RESPONSE), SseLimitException().toUiError(clock))
        assertEquals(Generic(Generic.Reason.UNEXPECTED_RESPONSE), SerializationException("bad").toUiError(clock))
        assertEquals(Generic(Generic.Reason.NETWORK), EOFException().toUiError(clock))
        assertIs<Generic>(IllegalStateException("engine").toUiError(clock))
    }
}
