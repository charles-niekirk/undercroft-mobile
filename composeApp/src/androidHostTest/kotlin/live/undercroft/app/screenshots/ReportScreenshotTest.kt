package live.undercroft.app.screenshots

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import live.undercroft.app.report.ReportActions
import live.undercroft.app.report.ReportContent
import live.undercroft.app.report.ReportUiState
import live.undercroft.app.report.groupByCategory
import live.undercroft.core.error.UiError
import live.undercroft.designsystem.attribution.LogoLoader
import org.junit.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The report screen in each state, from the fixtures. */
class ReportScreenshotTest : ScreenshotTest() {
    private val actions =
        ReportActions(onBack = {}, onRetry = {}, onOpenSettings = {}, onChangePostcode = {}, onOpenCard = {})
    private val logo = LogoLoader { placeholderLogo() }

    private fun screen(
        name: String,
        content: ReportContent,
        postcode: String = "ZZ1 1ZZ",
    ) = snapshot(name) {
        live.undercroft.app.report.ReportContent(
            state = ReportUiState(postcode, uprn = null, content = content),
            logoLoader = logo,
            actions = actions,
        )
    }

    @Test
    fun starting() = screen("report_starting", ReportContent.InProgress(emptyList()))

    /** complete.sse's first four cards: grouped by category, in progress. */
    @Test
    fun streaming() =
        screen("report_streaming", ReportContent.InProgress(groupByCategory(Fixtures.streamCards("complete").take(4))))

    /** complete.sse's summary and cards: the report in card_ids order, with the Ofcom logo. */
    @Test
    fun complete() {
        val summary = Fixtures.streamSummary("complete")
        val cards = Fixtures.streamCards("complete").associateBy { it.id }
        screen("report_complete", ReportContent.Complete(summary, summary.cardIds.map(cards::getValue)))
    }

    /** Wales: the jurisdiction banner and out-of-jurisdiction checks. */
    @Test
    fun completeInWales() {
        val (summary, cards) = Fixtures.reportAsSummary("wales")
        screen("report_complete_wales", ReportContent.Complete(summary, cards), postcode = "ZZ2 1ZZ")
    }

    @Test
    fun failed() =
        screen("report_failed", ReportContent.Failed(UiError.Generic(UiError.Generic.Reason.INCOMPLETE_REPORT)))

    /** Rate limited, 30 seconds into a countdown: Retry is disabled. */
    @Test
    fun rateLimited() =
        screen(
            "report_rate_limited",
            ReportContent.Failed(
                UiError
                    .TryLater(UiError.TryLater.Reason.RATE_LIMITED, 30.seconds, Instant.parse("2026-12-18T09:00:30Z")),
                retryInSeconds = 30,
            ),
        )

    @Test
    fun noKey() = screen("report_no_key", ReportContent.Failed(UiError.NoKey))

    @Test
    fun keyRefused() = screen("report_key_refused", ReportContent.Failed(UiError.KeyRefused))

    @Test
    fun postcodeNotFound() =
        screen(
            "report_postcode_not_found",
            ReportContent.Failed(UiError.InvalidQuery(UiError.InvalidQuery.Reason.POSTCODE_NOT_FOUND)),
            postcode = "ZZ9 9ZZ",
        )

    /**
     * Stands in for Ofcom's logo, which is not copied into this repo and is never fetched in
     * tests. It has the real logo's 3:1 shape.
     */
    private fun placeholderLogo(): ImageBitmap {
        val bitmap = ImageBitmap(240, 80)
        val canvas = Canvas(bitmap)
        canvas.drawRect(Rect(Offset.Zero, Size(240f, 80f)), Paint().apply { color = Color(0xFF3A3F4B) })
        canvas.drawRect(Rect(Offset(16f, 16f), Size(48f, 48f)), Paint().apply { color = Color(0xFFE2E4EA) })
        canvas.drawRect(Rect(Offset(80f, 28f), Size(144f, 24f)), Paint().apply { color = Color(0xFFE2E4EA) })
        return bitmap
    }
}
