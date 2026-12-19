package live.undercroft.app.report

import live.undercroft.app.resources.Res
import live.undercroft.app.resources.category_connectivity
import live.undercroft.app.resources.category_environment
import live.undercroft.app.resources.category_flood_risk
import live.undercroft.app.resources.category_ground
import live.undercroft.app.resources.category_nearby_development
import live.undercroft.app.resources.category_neighbourhood
import live.undercroft.app.resources.category_price_history
import live.undercroft.app.resources.category_renovation_restrictions
import live.undercroft.app.resources.category_running_costs
import live.undercroft.app.resources.category_unrecognised
import live.undercroft.app.resources.error_geocoder_unavailable
import live.undercroft.app.resources.error_incomplete
import live.undercroft.app.resources.error_invalid_postcode
import live.undercroft.app.resources.error_invalid_uprn
import live.undercroft.app.resources.error_key_refused
import live.undercroft.app.resources.error_network
import live.undercroft.app.resources.error_no_key
import live.undercroft.app.resources.error_not_ready
import live.undercroft.app.resources.error_overloaded
import live.undercroft.app.resources.error_postcode_not_found
import live.undercroft.app.resources.error_rate_limited
import live.undercroft.app.resources.error_saved_report_not_found
import live.undercroft.app.resources.error_server
import live.undercroft.app.resources.error_timeout
import live.undercroft.app.resources.error_try_later
import live.undercroft.app.resources.error_unexpected
import live.undercroft.app.resources.error_unsupported_territory
import live.undercroft.core.error.UiError
import live.undercroft.core.error.UiError.Generic
import live.undercroft.core.error.UiError.InvalidQuery
import live.undercroft.core.error.UiError.TryLater
import org.jetbrains.compose.resources.StringResource
import undercroft.client.model.Category

/** A category's heading while cards stream in. An unrecognised one is "Other checks". */
internal val Category.label: StringResource
    get() =
        when (this) {
            Category.RENOVATION_RESTRICTIONS -> Res.string.category_renovation_restrictions
            Category.NEARBY_DEVELOPMENT -> Res.string.category_nearby_development
            Category.FLOOD_RISK -> Res.string.category_flood_risk
            Category.RUNNING_COSTS -> Res.string.category_running_costs
            Category.CONNECTIVITY -> Res.string.category_connectivity
            Category.NEIGHBOURHOOD -> Res.string.category_neighbourhood
            Category.GROUND -> Res.string.category_ground
            Category.ENVIRONMENT -> Res.string.category_environment
            Category.PRICE_HISTORY -> Res.string.category_price_history
            Category.UNRECOGNISED -> Res.string.category_unrecognised
        }

/** What the report screen says for this failure. */
internal val UiError.message: StringResource
    get() =
        when (this) {
            is InvalidQuery -> {
                when (reason) {
                    InvalidQuery.Reason.INVALID_POSTCODE -> Res.string.error_invalid_postcode
                    InvalidQuery.Reason.POSTCODE_NOT_FOUND -> Res.string.error_postcode_not_found
                    InvalidQuery.Reason.UNSUPPORTED_TERRITORY -> Res.string.error_unsupported_territory
                    InvalidQuery.Reason.INVALID_UPRN -> Res.string.error_invalid_uprn
                }
            }

            UiError.NoKey -> {
                Res.string.error_no_key
            }

            UiError.KeyRefused -> {
                Res.string.error_key_refused
            }

            is TryLater -> {
                when (reason) {
                    TryLater.Reason.RATE_LIMITED -> Res.string.error_rate_limited

                    TryLater.Reason.OVERLOADED -> Res.string.error_overloaded

                    TryLater.Reason.NOT_READY -> Res.string.error_not_ready

                    TryLater.Reason.GEOCODER_UNAVAILABLE -> Res.string.error_geocoder_unavailable

                    // Not sent for a report stream (they come from saving), but said plainly if they are.
                    TryLater.Reason.REPORT_EXPIRING, TryLater.Reason.SAVED_REPORT_LIMIT -> Res.string.error_try_later
                }
            }

            UiError.SavedReportNotFound -> {
                Res.string.error_saved_report_not_found
            }

            is Generic -> {
                when (reason) {
                    Generic.Reason.TIMEOUT -> Res.string.error_timeout
                    Generic.Reason.SERVER -> Res.string.error_server
                    Generic.Reason.NETWORK -> Res.string.error_network
                    Generic.Reason.INCOMPLETE_REPORT -> Res.string.error_incomplete
                    Generic.Reason.UNEXPECTED_RESPONSE -> Res.string.error_unexpected
                }
            }
        }
