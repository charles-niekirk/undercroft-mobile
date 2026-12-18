package live.undercroft.designsystem

import live.undercroft.designsystem.report.hasBanner
import live.undercroft.designsystem.report.precisionNoteHeading
import undercroft.client.model.Country
import undercroft.client.model.Jurisdiction
import undercroft.client.model.PrecisionFallback
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReportHeaderLogicTest {
    @Test
    fun everyPrecisionFallbackHasItsOwnHeading() {
        val headings = PrecisionFallback.entries.map { precisionNoteHeading(it) }
        assertEquals(headings.size, headings.toSet().size)
    }

    @Test
    fun theBannerShowsOutsideEnglandOrWhenTheApiSendsOne() {
        Country.entries.filter { it != Country.ENGLAND }.forEach { country ->
            assertTrue(Jurisdiction(country, emptyList()).hasBanner(), "$country")
        }
        assertFalse(Jurisdiction(Country.ENGLAND, emptyList()).hasBanner())
        assertTrue(Jurisdiction(Country.ENGLAND, emptyList(), bannerMessage = "A banner.").hasBanner())
    }
}
