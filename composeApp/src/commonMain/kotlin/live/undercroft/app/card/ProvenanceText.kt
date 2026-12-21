package live.undercroft.app.card

import live.undercroft.app.resources.Res
import live.undercroft.app.resources.card_detail_match_address_match
import live.undercroft.app.resources.card_detail_match_address_match_body
import live.undercroft.app.resources.card_detail_match_area_statistic
import live.undercroft.app.resources.card_detail_match_area_statistic_body
import live.undercroft.app.resources.card_detail_match_contained_in_polygon
import live.undercroft.app.resources.card_detail_match_contained_in_polygon_body
import live.undercroft.app.resources.card_detail_match_postcode_match
import live.undercroft.app.resources.card_detail_match_postcode_match_body
import live.undercroft.app.resources.card_detail_match_proximity_metres
import live.undercroft.app.resources.card_detail_match_proximity_metres_body
import live.undercroft.app.resources.card_detail_match_unrecognised
import live.undercroft.app.resources.card_detail_match_unrecognised_body
import live.undercroft.app.resources.card_detail_match_uprn_match
import live.undercroft.app.resources.card_detail_match_uprn_match_body
import live.undercroft.app.resources.card_detail_source_coal_authority
import live.undercroft.app.resources.card_detail_source_defra_noise
import live.undercroft.app.resources.card_detail_source_deprivation
import live.undercroft.app.resources.card_detail_source_ea_environment
import live.undercroft.app.resources.card_detail_source_ea_flood_risk
import live.undercroft.app.resources.card_detail_source_ea_flood_warnings
import live.undercroft.app.resources.card_detail_source_epc
import live.undercroft.app.resources.card_detail_source_hmlr_price_paid
import live.undercroft.app.resources.card_detail_source_london_planning_datahub
import live.undercroft.app.resources.card_detail_source_nrw_flood
import live.undercroft.app.resources.card_detail_source_ofcom_broadband
import live.undercroft.app.resources.card_detail_source_onsud
import live.undercroft.app.resources.card_detail_source_os_open_uprn
import live.undercroft.app.resources.card_detail_source_planit
import live.undercroft.app.resources.card_detail_source_planning_data
import live.undercroft.app.resources.card_detail_source_police_uk
import live.undercroft.app.resources.card_detail_source_postcodes_io
import live.undercroft.app.resources.card_detail_source_radon
import live.undercroft.app.resources.card_detail_source_sepa_flood
import live.undercroft.app.resources.card_detail_source_unrecognised
import live.undercroft.app.resources.card_detail_unavailable_no_property_match
import live.undercroft.app.resources.card_detail_unavailable_not_configured
import live.undercroft.app.resources.card_detail_unavailable_out_of_jurisdiction
import live.undercroft.app.resources.card_detail_unavailable_rate_limited
import live.undercroft.app.resources.card_detail_unavailable_timeout
import live.undercroft.app.resources.card_detail_unavailable_unrecognised
import live.undercroft.app.resources.card_detail_unavailable_upstream_error
import org.jetbrains.compose.resources.StringResource
import undercroft.client.model.MatchType
import undercroft.client.model.SourceId
import undercroft.client.model.UnavailableReason

/** How a finding was tied to the property, in words: a short title, then what it means. */
internal class MatchWords(
    val title: StringResource,
    val meaning: StringResource,
)

/** The words for a [MatchType]. A missing or unknown one reads "Match not recognised". */
internal fun matchWords(type: MatchType): MatchWords =
    when (type) {
        MatchType.CONTAINED_IN_POLYGON -> {
            MatchWords(
                Res.string.card_detail_match_contained_in_polygon,
                Res.string.card_detail_match_contained_in_polygon_body,
            )
        }

        MatchType.PROXIMITY_METRES -> {
            MatchWords(
                Res.string.card_detail_match_proximity_metres,
                Res.string.card_detail_match_proximity_metres_body,
            )
        }

        MatchType.POSTCODE_MATCH -> {
            MatchWords(
                Res.string.card_detail_match_postcode_match,
                Res.string.card_detail_match_postcode_match_body,
            )
        }

        MatchType.UPRN_MATCH -> {
            MatchWords(Res.string.card_detail_match_uprn_match, Res.string.card_detail_match_uprn_match_body)
        }

        MatchType.AREA_STATISTIC -> {
            MatchWords(
                Res.string.card_detail_match_area_statistic,
                Res.string.card_detail_match_area_statistic_body,
            )
        }

        MatchType.ADDRESS_MATCH -> {
            MatchWords(
                Res.string.card_detail_match_address_match,
                Res.string.card_detail_match_address_match_body,
            )
        }

        MatchType.UNRECOGNISED -> {
            MatchWords(
                Res.string.card_detail_match_unrecognised,
                Res.string.card_detail_match_unrecognised_body,
            )
        }
    }

/** What an unavailable reason means, in a sentence or two. A missing reason reads as an unrecognised one. */
internal fun unavailableExplanation(reason: UnavailableReason?): StringResource =
    when (reason) {
        UnavailableReason.UPSTREAM_ERROR -> Res.string.card_detail_unavailable_upstream_error
        UnavailableReason.TIMEOUT -> Res.string.card_detail_unavailable_timeout
        UnavailableReason.RATE_LIMITED -> Res.string.card_detail_unavailable_rate_limited
        UnavailableReason.OUT_OF_JURISDICTION -> Res.string.card_detail_unavailable_out_of_jurisdiction
        UnavailableReason.NOT_CONFIGURED -> Res.string.card_detail_unavailable_not_configured
        UnavailableReason.NO_PROPERTY_MATCH -> Res.string.card_detail_unavailable_no_property_match
        UnavailableReason.UNRECOGNISED, null -> Res.string.card_detail_unavailable_unrecognised
    }

/** The name of a data source. */
internal fun sourceName(source: SourceId): StringResource =
    when (source) {
        SourceId.POSTCODES_IO -> Res.string.card_detail_source_postcodes_io
        SourceId.PLANNING_DATA -> Res.string.card_detail_source_planning_data
        SourceId.EA_FLOOD_WARNINGS -> Res.string.card_detail_source_ea_flood_warnings
        SourceId.EA_FLOOD_RISK -> Res.string.card_detail_source_ea_flood_risk
        SourceId.POLICE_UK -> Res.string.card_detail_source_police_uk
        SourceId.OS_OPEN_UPRN -> Res.string.card_detail_source_os_open_uprn
        SourceId.ONSUD -> Res.string.card_detail_source_onsud
        SourceId.EPC -> Res.string.card_detail_source_epc
        SourceId.OFCOM_BROADBAND -> Res.string.card_detail_source_ofcom_broadband
        SourceId.HMLR_PRICE_PAID -> Res.string.card_detail_source_hmlr_price_paid
        SourceId.PLANIT -> Res.string.card_detail_source_planit
        SourceId.LONDON_PLANNING_DATAHUB -> Res.string.card_detail_source_london_planning_datahub
        SourceId.COAL_AUTHORITY -> Res.string.card_detail_source_coal_authority
        SourceId.RADON -> Res.string.card_detail_source_radon
        SourceId.DEPRIVATION -> Res.string.card_detail_source_deprivation
        SourceId.EA_ENVIRONMENT -> Res.string.card_detail_source_ea_environment
        SourceId.DEFRA_NOISE -> Res.string.card_detail_source_defra_noise
        SourceId.NRW_FLOOD -> Res.string.card_detail_source_nrw_flood
        SourceId.SEPA_FLOOD -> Res.string.card_detail_source_sepa_flood
        SourceId.UNRECOGNISED -> Res.string.card_detail_source_unrecognised
    }
