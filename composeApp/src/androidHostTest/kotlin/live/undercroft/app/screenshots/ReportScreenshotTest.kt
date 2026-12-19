package live.undercroft.app.screenshots

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.dp
import kotlinx.datetime.TimeZone
import live.undercroft.app.report.ReportActions
import live.undercroft.app.report.ReportContent
import live.undercroft.app.report.ReportUiState
import live.undercroft.app.report.SaveActions
import live.undercroft.app.report.SaveShareSection
import live.undercroft.app.report.SaveUiState
import live.undercroft.app.report.groupByCategory
import live.undercroft.core.error.UiError
import live.undercroft.core.saved.SavedReportRef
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

    private val saveActions = SaveActions(onSaveAndShare = {}, onOpenSettings = {})
    private val saved =
        SavedReportRef(
            id = "rpt_0f1e2d3c4b5a69788796a5b4c3d2e1f00f1e2d3c4b5a6978",
            postcode = "ZZ1 1ZZ",
            uprn = "900000000001",
            savedAt = Instant.parse("2026-12-11T09:30:01Z"),
            expiresAt = Instant.parse("2026-12-25T09:30:00Z"),
        )

    /** Just the "Save and share" section, in [state]. */
    private fun save(
        name: String,
        state: SaveUiState,
    ) = snapshot(name) {
        SaveShareSection(state, saveActions, Modifier.padding(16.dp), zone = TimeZone.UTC)
    }

    @Test
    fun saveIdle() = save("save_idle", SaveUiState.Idle)

    @Test
    fun saveSaving() = save("save_saving", SaveUiState.Saving)

    @Test
    fun saveSaved() = save("save_saved", SaveUiState.Saved(saved, sharePending = false))

    /** `report-expiring`, 30 minutes before it can be tried again: Retry is disabled. */
    @Test
    fun saveReportExpiring() =
        save(
            "save_report_expiring",
            SaveUiState.Failed(
                UiError
                    .TryLater(
                        UiError.TryLater.Reason.REPORT_EXPIRING,
                        1800.seconds,
                        Instant.parse("2026-12-18T09:30:00Z"),
                    ),
                retryInSeconds = 1800,
            ),
        )

    /** `saved-report-limit`, with a countdown running. */
    @Test
    fun saveLimit() =
        save(
            "save_limit",
            SaveUiState.Failed(
                UiError
                    .TryLater(
                        UiError.TryLater.Reason.SAVED_REPORT_LIMIT,
                        90.seconds,
                        Instant.parse("2026-12-18T09:01:30Z"),
                    ),
                retryInSeconds = 90,
            ),
        )

    @Test
    fun saveFailed() = save("save_failed", SaveUiState.Failed(UiError.Generic(UiError.Generic.Reason.NETWORK)))

    @Test
    fun saveKeyRefused() = save("save_key_refused", SaveUiState.Failed(UiError.KeyRefused))

    /** The complete report with its "Save and share" section, in the screen's place. */
    @Test
    fun completeWithSave() {
        val summary = Fixtures.streamSummary("complete")
        val cards = Fixtures.streamCards("complete").associateBy { it.id }
        snapshot("report_complete_save") {
            live.undercroft.app.report.ReportContent(
                state =
                    ReportUiState(
                        "ZZ1 1ZZ",
                        uprn = null,
                        content = ReportContent.Complete(summary, summary.cardIds.map(cards::getValue)),
                    ),
                logoLoader = logo,
                actions = actions,
                saveAndShare = { SaveShareSection(SaveUiState.Idle, saveActions, zone = TimeZone.UTC) },
            )
        }
    }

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
