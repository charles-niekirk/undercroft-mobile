package live.undercroft.app.report

import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.time.Instant

/** The shared text, read from the same string resources the app uses. */
@RunWith(RobolectricTestRunner::class)
class ShareTextTest {
    private val utc = TimeZone.UTC

    @Test
    fun aBuildingReportSharesItsIdPostcodeUprnAndExpiry() =
        runTest {
            assertEquals(
                """
                Undercroft saved report rpt_0f1e2d3c4b5a69788796a5b4c3d2e1f00f1e2d3c4b5a6978
                Postcode ZZ1 1ZZ, UPRN 900000000001
                Expires 25 December 2026; opens in Undercroft with an API key.
                """.trimIndent(),
                shareText(SAVED_REF, utc),
            )
        }

    @Test
    fun aPostcodeReportSaysItIsThePostcodesCentre() =
        runTest {
            assertEquals(
                """
                Undercroft saved report rpt_0f1e2d3c4b5a69788796a5b4c3d2e1f00f1e2d3c4b5a6978
                Postcode ZZ1 1ZZ (this postcode’s centre)
                Expires 25 December 2026; opens in Undercroft with an API key.
                """.trimIndent(),
                shareText(SAVED_REF.copy(uprn = null), utc),
            )
        }

    @Test
    fun theExpiryIsADateInTheZoneGiven() {
        val late = Instant.parse("2026-12-25T23:30:00Z")
        assertEquals("25 December 2026", formatDate(late, utc))
        assertEquals("26 December 2026", formatDate(late, TimeZone.of("Europe/Paris")))
    }
}
