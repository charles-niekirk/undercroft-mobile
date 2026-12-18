package live.undercroft.designsystem.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import live.undercroft.designsystem.UndercroftTheme
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Screenshot tests: Robolectric with native graphics, a phone-width window at xhdpi, and a
 * pinned SDK so the images don't move with Robolectric's default. Images are as tall as their
 * content.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h2400dp-xhdpi")
abstract class ScreenshotTest {
    /**
     * Captures [content] twice, as `screenshots/<name>_light.png` and `<name>_dark.png`, on the
     * theme's background.
     */
    protected fun snapshot(
        name: String,
        content: @Composable () -> Unit,
    ) {
        for (dark in listOf(false, true)) {
            val theme = if (dark) "dark" else "light"
            captureRoboImage("$GOLDEN_DIR/${name}_$theme.png") {
                UndercroftTheme(darkTheme = dark) {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        Box(Modifier.fillMaxWidth().padding(16.dp)) {
                            content()
                        }
                    }
                }
            }
        }
    }

    private companion object {
        /** Where the golden images live, relative to the module (Gradle runs tests from there). */
        const val GOLDEN_DIR = "screenshots"
    }
}
