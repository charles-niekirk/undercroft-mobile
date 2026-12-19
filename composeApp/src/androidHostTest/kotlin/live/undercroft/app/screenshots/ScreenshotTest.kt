package live.undercroft.app.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import com.github.takahirom.roborazzi.captureRoboImage
import live.undercroft.designsystem.UndercroftTheme
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Whole-screen screenshot tests: Robolectric with native graphics, a phone-width window at
 * xhdpi, and a pinned SDK, as in designsystem. The window is tall so a complete report fits;
 * images are as tall as their content.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h5000dp-xhdpi")
abstract class ScreenshotTest {
    /** Captures [content] as `screenshots/<name>_light.png` and `<name>_dark.png`. */
    protected fun snapshot(
        name: String,
        content: @Composable () -> Unit,
    ) {
        for (dark in listOf(false, true)) {
            val theme = if (dark) "dark" else "light"
            captureRoboImage("$GOLDEN_DIR/${name}_$theme.png") {
                // Inspection mode, as in a preview: the screens draw still progress bars.
                CompositionLocalProvider(LocalInspectionMode provides true) {
                    UndercroftTheme(darkTheme = dark) {
                        Surface(color = MaterialTheme.colorScheme.background) { content() }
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
