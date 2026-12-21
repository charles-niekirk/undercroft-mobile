package live.undercroft.app.search

import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.MutableStateFlow
import live.undercroft.app.report.ReportContent
import live.undercroft.app.report.ReportUiState
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertSame

class ReportStatesTest {
    private val first = MutableStateFlow(ReportUiState("ZZ1 1ZZ", null, ReportContent.InProgress(emptyList())))
    private val second = MutableStateFlow(ReportUiState("ZZ2 1ZZ", null, ReportContent.InProgress(emptyList())))

    private val stack: List<NavKey> =
        listOf(SearchHome, ReportKey("ZZ1 1ZZ"), CardKey("flood.zone"), ReportKey("ZZ2 1ZZ"), CardKey("crime.street"))

    @Test
    fun aCardReadsTheNearestReportBelowIt() {
        val reports = ReportStates()
        reports.register(1, first)
        reports.register(3, second)
        assertSame(first, reports.below(stack, 2))
        assertSame(second, reports.below(stack, 4))
    }

    @Test
    fun noReportBelowMeansNoState() {
        val reports = ReportStates()
        reports.register(1, first)
        assertNull(reports.below(stack, 1))
        // Restored straight to a card: the report's screen never ran, so nothing was registered.
        assertNull(ReportStates().below(stack, 2))
    }

    @Test
    fun poppedReportsAreForgotten() {
        val reports = ReportStates()
        reports.register(1, first)
        reports.register(3, second)
        reports.trim(3)
        assertSame(first, reports.below(stack, 2))
        assertNull(reports.below(stack, 4))
    }
}
