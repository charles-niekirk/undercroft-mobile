package live.undercroft.app.card

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class DateFormatTest {
    private val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    @Test
    fun aDateReadsDayMonthYear() {
        assertEquals("1 Sep 2026", formatDate(LocalDate(2026, 9, 1), months))
    }

    @Test
    fun anInstantIsShownInUtcToTheMinute() {
        assertEquals("18 Dec 2026, 09:05", formatInstantUtc(Instant.parse("2026-12-18T09:05:59Z"), months))
    }

    @Test
    fun aZoneOffsetIsConvertedToUtc() {
        assertEquals("19 Jan 2027, 00:30", formatInstantUtc(Instant.parse("2027-01-19T01:30:00+01:00"), months))
    }

    @Test
    fun onlyWebAddressesAreOfferedToTheBrowser() {
        assertEquals(true, "https://example.invalid/data".isWebLink())
        assertEquals(true, "http://example.invalid/".isWebLink())
        assertEquals(false, "javascript:alert(1)".isWebLink())
        assertEquals(false, "file:///etc/passwd".isWebLink())
        assertEquals(false, "".isWebLink())
    }
}
