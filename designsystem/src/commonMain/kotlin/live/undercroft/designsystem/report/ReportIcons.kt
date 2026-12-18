package live.undercroft.designsystem.report

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Icons for the report header. Paths are Material Symbols' (Apache 2.0). */
internal object ReportIcons {
    /** A pin: the report is for one building. */
    val Place: ImageVector by lazy {
        icon(
            "Place",
            "M12,2C8.13,2 5,5.13 5,9c0,5.25 7,13 7,13s7,-7.75 7,-13c0,-3.87 -3.13,-7 -7,-7z" +
                "M12,11.5c-1.38,0 -2.5,-1.12 -2.5,-2.5s1.12,-2.5 2.5,-2.5 2.5,1.12 2.5,2.5 -1.12,2.5 -2.5,2.5z",
        )
    }

    /** A ring and its centre: the report is for the postcode's centre. */
    val Centre: ImageVector by lazy {
        icon(
            "Centre",
            "M12,2C6.49,2 2,6.49 2,12s4.49,10 10,10 10,-4.49 10,-10S17.51,2 12,2z" +
                "M12,20c-4.41,0 -8,-3.59 -8,-8s3.59,-8 8,-8 8,3.59 8,8 -3.59,8 -8,8z" +
                "M15,12c0,1.66 -1.34,3 -3,3s-3,-1.34 -3,-3 1.34,-3 3,-3 3,1.34 3,3z",
        )
    }

    /** A map: the jurisdiction banner. */
    val Map: ImageVector by lazy {
        icon(
            "Map",
            "M20.5,3l-0.16,0.03L15,5.1 9,3 3.36,4.9c-0.21,0.07 -0.36,0.25 -0.36,0.48V20.5c0,0.28 0.22,0.5 0.5,0.5" +
                "l0.16,-0.03L9,18.9l6,2.1 5.64,-1.9c0.21,-0.07 0.36,-0.25 0.36,-0.48V3.5" +
                "c0,-0.28 -0.22,-0.5 -0.5,-0.5z" +
                "M10,5.47l4,1.4v11.66l-4,-1.4V5.47zM5,6.46l3,-1.01v11.7l-3,1.16V6.46z" +
                "M19,17.54l-3,1.01V6.86l3,-1.16v11.84z",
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
