package live.undercroft.designsystem

import androidx.compose.ui.graphics.Color
import live.undercroft.designsystem.severity.SeverityColors
import live.undercroft.designsystem.severity.SeverityPalette
import live.undercroft.designsystem.severity.SeverityStyle
import undercroft.client.model.Severity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SeverityTest {
    @Test
    fun everySeverityHasItsOwnLabelAndIcon() {
        val styles = Severity.entries.map { SeverityStyle.of(it) }
        assertEquals(Severity.entries.size, styles.toSet().size)
        assertEquals(styles.size, styles.map { it.label }.toSet().size)
        assertEquals(styles.size, styles.map { it.icon }.toSet().size)
    }

    @Test
    fun unavailableAndUnrecognisedAreNeverStyledAsClear() {
        assertNotEquals(SeverityStyle.Clear, SeverityStyle.of(Severity.UNAVAILABLE))
        assertNotEquals(SeverityStyle.Clear, SeverityStyle.of(Severity.UNRECOGNISED))
        for (palette in listOf(SeverityPalette.Light, SeverityPalette.Dark)) {
            assertNotEquals(palette.clear, palette.of(Severity.UNAVAILABLE))
            assertNotEquals(palette.clear, palette.of(Severity.UNRECOGNISED))
        }
    }

    @Test
    fun clearIsNeverGreen() {
        for (palette in listOf(SeverityPalette.Light, SeverityPalette.Dark)) {
            palette.clear.all().forEach { color ->
                assertTrue(!color.isGreenish(), "CLEAR uses a green: $color")
            }
        }
    }

    @Test
    fun noSeverityIsGreen() {
        for (palette in listOf(SeverityPalette.Light, SeverityPalette.Dark)) {
            Severity.entries.flatMap { palette.of(it).all() }.forEach { color ->
                assertTrue(!color.isGreenish(), "A severity uses a green: $color")
            }
        }
    }

    private fun SeverityColors.all() = listOf(accent, container, onContainer)

    // Green dominates when its channel clearly exceeds both red and blue.
    private fun Color.isGreenish(): Boolean = green - maxOf(red, blue) > 0.04f
}
