package live.undercroft.designsystem.screenshots

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import live.undercroft.designsystem.attribution.AttributionBlock
import live.undercroft.designsystem.attribution.LogoLoader
import org.junit.Test

/**
 * The attribution block for a report with Ofcom's card: with the logo, and with the text the
 * block falls back to when the logo can't be loaded.
 */
class AttributionScreenshotTest : ScreenshotTest() {
    private val attributions = Fixtures.report("england-building").attributions

    @Test
    fun withLogo() =
        snapshot("attributions_with_logo") {
            AttributionBlock(attributions, logoLoader = { placeholderLogo() })
        }

    @Test
    fun withoutLogo() =
        snapshot("attributions_without_logo") {
            AttributionBlock(attributions, logoLoader = { null })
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
