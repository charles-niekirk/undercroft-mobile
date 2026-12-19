package live.undercroft.app.screenshots

import androidx.compose.foundation.text.input.TextFieldState
import kotlinx.datetime.TimeZone
import live.undercroft.app.report.ReportActions
import live.undercroft.app.report.ReportContent
import live.undercroft.app.report.ReportUiState
import live.undercroft.app.saved.SavedReportContent
import live.undercroft.app.saved.SavedReportUiState
import live.undercroft.app.saved.SavedScreen
import live.undercroft.core.error.UiError
import live.undercroft.designsystem.attribution.LogoLoader
import org.junit.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The Saved tab: the id field, and a saved report in each state. */
class SavedScreenshotTest : ScreenshotTest() {
    private val actions =
        ReportActions(onBack = {}, onRetry = {}, onOpenSettings = {}, onChangePostcode = {}, onOpenCard = {})

    private fun screen(
        name: String,
        state: SavedReportUiState,
    ) = snapshot(name) {
        SavedReportContent(state, LogoLoader { placeholderLogo() }, actions, timeZone = TimeZone.UTC)
    }

    @Test
    fun empty() = snapshot("saved_empty") { SavedScreen(onOpen = {}) }

    @Test
    fun typed() =
        snapshot("saved_typed") {
            SavedScreen(onOpen = {}, reportId = TextFieldState(Fixtures.savedReport().id))
        }

    /** Not an `rpt_` id: the hint says so, and Open stays disabled. */
    @Test
    fun notAnId() = snapshot("saved_not_an_id") { SavedScreen(onOpen = {}, reportId = TextFieldState("ZZ1 1ZZ")) }

    @Test
    fun opening() = screen("saved_report_opening", SavedReportUiState.Opening)

    /** saved-report.json: the building report as saved, under its dates, with every card and its caveats. */
    @Test
    fun loaded() {
        val saved = Fixtures.savedReport()
        val (summary, cards) = Fixtures.reportAsSummary("england-building")
        screen(
            "saved_report_loaded",
            SavedReportUiState.Loaded(
                savedAt = Instant.parse(saved.savedAt.toString()),
                expiresAt = Instant.parse(saved.expiresAt.toString()),
                report =
                    ReportUiState(
                        summary.query.postcode,
                        summary.query.uprn,
                        ReportContent.Complete(summary, cards),
                    ),
            ),
        )
    }

    /** Wales, saved: the jurisdiction banner and precision still show. */
    @Test
    fun loadedInWales() {
        val (summary, cards) = Fixtures.reportAsSummary("wales")
        screen(
            "saved_report_loaded_wales",
            SavedReportUiState.Loaded(
                savedAt = Instant.parse("2026-12-11T09:30:01Z"),
                expiresAt = Instant.parse("2026-12-25T09:30:00Z"),
                report =
                    ReportUiState(
                        summary.query.postcode,
                        summary.query.uprn,
                        ReportContent.Complete(summary, cards),
                    ),
            ),
        )
    }

    /** 404 saved-report-not-found: "expired, or never existed". */
    @Test
    fun notFound() = screen("saved_report_not_found", SavedReportUiState.Failed(UiError.SavedReportNotFound))

    @Test
    fun serverError() =
        screen(
            "saved_report_server_error",
            SavedReportUiState.Failed(UiError.Generic(UiError.Generic.Reason.SERVER, "internal")),
        )

    /** Rate limited, 30 seconds into a countdown: Retry is disabled. */
    @Test
    fun rateLimited() =
        screen(
            "saved_report_rate_limited",
            SavedReportUiState.Failed(
                UiError
                    .TryLater(UiError.TryLater.Reason.RATE_LIMITED, 30.seconds, Instant.parse("2026-12-18T09:00:30Z")),
                retryInSeconds = 30,
            ),
        )

    @Test
    fun keyRefused() = screen("saved_report_key_refused", SavedReportUiState.Failed(UiError.KeyRefused))
}
