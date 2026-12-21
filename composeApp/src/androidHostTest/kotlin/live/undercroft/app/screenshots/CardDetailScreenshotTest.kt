package live.undercroft.app.screenshots

import live.undercroft.app.card.CardDetailContent
import org.junit.Test
import undercroft.client.model.CatchCard
import undercroft.client.model.MatchType
import undercroft.client.model.UnavailableReason

/**
 * The card detail screen from the fixtures' cards: each match type, a stale card, a cached one,
 * a CLEAR card with details, and each unavailable reason. Variants of a fixture card change only
 * the field under test.
 */
class CardDetailScreenshotTest : ScreenshotTest() {
    private val england = Fixtures.report("england-building").cards.associateBy { it.id }
    private val wales = Fixtures.report("wales").cards.associateBy { it.id }

    private fun detail(
        name: String,
        card: CatchCard?,
    ) = snapshot(name) { CardDetailContent(card = card, onBack = {}, onOpenLink = {}) }

    private fun CatchCard.matching(type: MatchType) = copy(provenance = provenance.copy(matchType = type))

    private fun CatchCard.because(reason: UnavailableReason) = copy(unavailableReason = reason)

    @Test
    fun matchContainedInPolygon() = detail("card_detail_match_contained_in_polygon", england.getValue("flood.zone"))

    /** The noise card is also cached and stale, and has nested details. */
    @Test
    fun matchProximityAndStale() = detail("card_detail_stale_proximity", england.getValue("environment.noise"))

    @Test
    fun matchProximityFresh() =
        detail(
            "card_detail_match_proximity_metres",
            england.getValue("planning.constraints").matching(MatchType.PROXIMITY_METRES),
        )

    @Test
    fun matchPostcode() =
        detail(
            "card_detail_match_postcode",
            england.getValue("planning.constraints").matching(MatchType.POSTCODE_MATCH),
        )

    @Test
    fun matchUprn() = detail("card_detail_match_uprn", england.getValue("broadband.coverage"))

    /** The crime card is served from cache but not stale. */
    @Test
    fun matchAreaStatisticAndCached() = detail("card_detail_cached_area_statistic", england.getValue("crime.street"))

    @Test
    fun matchAddress() =
        detail("card_detail_match_address", england.getValue("broadband.coverage").matching(MatchType.ADDRESS_MATCH))

    @Test
    fun matchUnrecognised() =
        detail("card_detail_match_unrecognised", england.getValue("flood.zone").matching(MatchType.UNRECOGNISED))

    @Test
    fun unavailableNoPropertyMatch() =
        detail("card_detail_unavailable_no_property_match", england.getValue("epc.certificate"))

    @Test
    fun unavailableNotConfigured() = detail("card_detail_unavailable_not_configured", england.getValue("ground.radon"))

    @Test
    fun unavailableTimeout() = detail("card_detail_unavailable_timeout", england.getValue("price-paid.sales"))

    @Test
    fun unavailableUpstreamError() =
        detail("card_detail_unavailable_upstream_error", england.getValue("environment.landfill"))

    @Test
    fun unavailableRateLimited() =
        detail("card_detail_unavailable_rate_limited", england.getValue("ground.coal-mining"))

    @Test
    fun unavailableOutOfJurisdiction() =
        detail("card_detail_unavailable_out_of_jurisdiction", wales.getValue("planning.constraints"))

    @Test
    fun unavailableUnrecognisedReason() =
        detail(
            "card_detail_unavailable_unrecognised",
            england.getValue("epc.certificate").because(UnavailableReason.UNRECOGNISED),
        )

    /** Reached with no card: the report is no longer open, or failed and discarded its cards. */
    @Test
    fun missing() = detail("card_detail_missing", null)
}
