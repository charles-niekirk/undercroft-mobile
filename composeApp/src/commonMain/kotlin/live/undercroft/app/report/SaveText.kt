package live.undercroft.app.report

import live.undercroft.app.resources.Res
import live.undercroft.app.resources.save_error_report_expiring
import live.undercroft.app.resources.save_error_saved_report_limit
import live.undercroft.core.error.UiError
import org.jetbrains.compose.resources.StringResource

/**
 * What "Save and share" says for this failure. A save has two refusals a report doesn't:
 * `report-expiring` and `saved-report-limit`; the rest read as they do on the report screen.
 */
internal val UiError.saveMessage: StringResource
    get() =
        when {
            this is UiError.TryLater && reason == UiError.TryLater.Reason.REPORT_EXPIRING -> {
                Res.string.save_error_report_expiring
            }

            this is UiError.TryLater && reason == UiError.TryLater.Reason.SAVED_REPORT_LIMIT -> {
                Res.string.save_error_saved_report_limit
            }

            else -> {
                message
            }
        }
