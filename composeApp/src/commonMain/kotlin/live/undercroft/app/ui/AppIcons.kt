package live.undercroft.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The app's few icons, 24 × 24, tinted by the caller. Paths are Material Symbols' (Apache 2.0). */
internal object AppIcons {
    /** Back: an arrow pointing left. */
    val ArrowBack: ImageVector by lazy {
        ImageVector
            .Builder("ArrowBack", 24.dp, 24.dp, 24f, 24f, autoMirror = true)
            .addPath(
                pathData = addPathNodes("M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z"),
                fill = SolidColor(Color.Black),
            ).build()
    }

    /** Warning: a triangle with an exclamation mark. */
    val Warning: ImageVector by lazy {
        ImageVector
            .Builder("Warning", 24.dp, 24.dp, 24f, 24f)
            .addPath(
                pathData = addPathNodes("M1,21h22L12,2 1,21zM13,18h-2v-2h2v2zM13,14h-2v-4h2v4z"),
                fill = SolidColor(Color.Black),
            ).build()
    }
}
