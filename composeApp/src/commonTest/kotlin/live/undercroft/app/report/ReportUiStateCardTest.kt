package live.undercroft.app.report

import undercroft.client.model.Category
import undercroft.client.model.Severity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReportUiStateCardTest {
    private val flood = TestReports.card("flood.zone", Category.FLOOD_RISK, Severity.AMBER)
    private val crime = TestReports.card("crime.street", Category.NEIGHBOURHOOD)

    private fun state(content: ReportContent) = ReportUiState("ZZ1 1ZZ", null, content)

    @Test
    fun findsACardWhileStreaming() {
        val streaming = state(ReportContent.InProgress(groupByCategory(listOf(flood, crime))))
        assertEquals(crime, streaming.card("crime.street"))
        assertNull(streaming.card("epc.certificate"))
    }

    @Test
    fun findsACardInACompleteReport() {
        val cards = listOf(flood, crime)
        val complete = state(ReportContent.Complete(TestReports.summary(cards), cards))
        assertEquals(flood, complete.card("flood.zone"))
        assertNull(complete.card("nope"))
    }

    @Test
    fun aFailedReportHasNoCards() {
        val failed = state(ReportContent.Failed(live.undercroft.core.error.UiError.NoKey))
        assertNull(failed.card("flood.zone"))
    }
}
