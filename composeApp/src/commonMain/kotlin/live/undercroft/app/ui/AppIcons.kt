package live.undercroft.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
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

    /** A pin: the report's point is a building. */
    val Place: ImageVector by lazy {
        icon(
            "Place",
            "M12,2C8.13,2 5,5.13 5,9c0,5.25 7,13 7,13s7,-7.75 7,-13c0,-3.87 -3.13,-7 -7,-7z" +
                "M12,11.5c-1.38,0 -2.5,-1.12 -2.5,-2.5s1.12,-2.5 2.5,-2.5 2.5,1.12 2.5,2.5 -1.12,2.5 -2.5,2.5z",
        )
    }

    /** A ring and its centre: the report's point is the postcode's centre. */
    val Centre: ImageVector by lazy {
        icon(
            "Centre",
            "M12,2C6.49,2 2,6.49 2,12s4.49,10 10,10 10,-4.49 10,-10S17.51,2 12,2z" +
                "M12,20c-4.41,0 -8,-3.59 -8,-8s3.59,-8 8,-8 8,3.59 8,8 -3.59,8 -8,8z" +
                "M15,12c0,1.66 -1.34,3 -3,3s-3,-1.34 -3,-3 1.34,-3 3,-3 3,1.34 3,3z",
        )
    }

    private fun icon(
        name: String,
        pathData: String,
    ): ImageVector =
        ImageVector
            .Builder(name, 24.dp, 24.dp, 24f, 24f)
            .addPath(
                pathData = addPathNodes(pathData),
                pathFillType = PathFillType.EvenOdd,
                fill = SolidColor(Color.Black),
            ).build()
}
