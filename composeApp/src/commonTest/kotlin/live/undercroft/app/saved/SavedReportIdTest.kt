package live.undercroft.app.saved

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class SavedReportIdTest {
    private val id = "rpt_0f1e2d3c4b5a69788796a5b4c3d2e1f00f1e2d3c4b5a6978"

    @Test
    fun aBareIdIsTaken() = assertEquals(id, SavedReportId.extract(id))

    @Test
    fun spacesAroundAPasteAreIgnored() = assertEquals(id, SavedReportId.extract("  $id\n"))

    @Test
    fun anIdInSharedTextIsFound() =
        assertEquals(id, SavedReportId.extract("Undercroft report for ZZ1 1ZZ (UPRN 900000000001): $id"))

    @Test
    fun anIdPastedInCapitalsIsLowerCased() =
        assertEquals(id, SavedReportId.extract(id.uppercase().replace("RPT_", "rpt_")))

    @Test
    fun textWithNoIdIsNull() {
        assertNull(SavedReportId.extract(""))
        assertNull(SavedReportId.extract("ZZ1 1ZZ"))
        assertNull(SavedReportId.extract("rpt_abc"))
        assertNull(SavedReportId.extract("rpt_" + "g".repeat(48)))
    }

    @Test
    fun datesShowTheDayAndTheTime() {
        assertEquals("11 Dec 2026, 09:30", formatSavedDate(Instant.parse("2026-12-11T09:30:01Z"), TimeZone.UTC))
        assertEquals("1 Jan 2027, 00:05", formatSavedDate(Instant.parse("2027-01-01T00:05:00Z"), TimeZone.UTC))
    }

    @Test
    fun datesAreInTheGivenZone() {
        val summer = Instant.parse("2026-07-01T23:30:00Z")
        assertEquals("2 Jul 2026, 00:30", formatSavedDate(summer, TimeZone.of("Europe/London")))
    }
}
