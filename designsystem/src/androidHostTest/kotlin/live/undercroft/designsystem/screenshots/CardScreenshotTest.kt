package live.undercroft.designsystem.screenshots

import live.undercroft.designsystem.card.CatchCardSummary
import org.junit.Test
import undercroft.client.model.CatchCard
import undercroft.client.model.Severity
import undercroft.client.model.UnavailableReason

/** Each severity, stale, and each unavailable reason, from the fixtures. */
class CardScreenshotTest : ScreenshotTest() {
    private val building = "england-building"

    private fun card(
        name: String,
        card: CatchCard,
    ) = snapshot("card_$name") { CatchCardSummary(card) }

    @Test
    fun red() = card("red", Fixtures.card(building, "flood.zone"))

    @Test
    fun amberStale() = card("amber_stale", Fixtures.card(building, "environment.noise"))

    @Test
    fun info() = card("info", Fixtures.card(building, "crime.street"))

    @Test
    fun clear() = card("clear", Fixtures.card(building, "broadband.coverage"))

    /** A severity from a newer API (`unknown-enum.sse`): never shown as clear. */
    @Test
    fun unrecognised() =
        card("unrecognised", Fixtures.streamCards("unknown-enum").single { it.severity == Severity.UNRECOGNISED })

    @Test
    fun unavailableUpstreamError() = card("unavailable_upstream_error", Fixtures.card(building, "environment.landfill"))

    @Test
    fun unavailableTimeout() = card("unavailable_timeout", Fixtures.card(building, "price-paid.sales"))

    @Test
    fun unavailableRateLimited() = card("unavailable_rate_limited", Fixtures.card(building, "ground.coal-mining"))

    @Test
    fun unavailableOutOfJurisdiction() = card("unavailable_out_of_jurisdiction", Fixtures.card("wales", "flood.zone"))

    @Test
    fun unavailableNotConfigured() = card("unavailable_not_configured", Fixtures.card(building, "ground.radon"))

    @Test
    fun unavailableNoPropertyMatch() = card("unavailable_no_property_match", Fixtures.card(building, "epc.certificate"))

    /** An unknown reason (`ON_HOLIDAY` in `unknown-enum.sse`) on an UNAVAILABLE card. */
    @Test
    fun unavailableUnrecognised() {
        val future =
            Fixtures.streamCards("unknown-enum").single { it.unavailableReason == UnavailableReason.UNRECOGNISED }
        card("unavailable_unrecognised", future.copy(severity = Severity.UNAVAILABLE))
    }
}
