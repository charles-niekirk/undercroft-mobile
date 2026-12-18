package live.undercroft.designsystem.severity

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The severity icons, 24 × 24, drawn in one colour (tinted by the caller). The paths are
 * Material Symbols' (Apache 2.0) except the dashed circle. CLEAR is an empty circle: there is
 * deliberately no tick anywhere in the design system.
 */
object SeverityIcons {
    /** RED: a filled warning triangle. */
    val WarningFilled: ImageVector by lazy {
        icon("WarningFilled", "M1,21h22L12,2 1,21zM13,18h-2v-2h2v2zM13,14h-2v-4h2v4z")
    }

    /** AMBER: an outlined warning triangle. */
    val WarningOutlined: ImageVector by lazy {
        icon(
            "WarningOutlined",
            "M12,5.99L19.53,19H4.47L12,5.99M12,2L1,21h22L12,2zM13,16h-2v2h2v-2zM13,10h-2v4h2v-4z",
        )
    }

    /** INFO: an "i" in a circle. */
    val Info: ImageVector by lazy {
        icon(
            "Info",
            "M11,7h2v2h-2zM11,11h2v6h-2zM12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2z" +
                "M12,20c-4.41,0 -8,-3.59 -8,-8s3.59,-8 8,-8 8,3.59 8,8 -3.59,8 -8,8z",
        )
    }

    /** CLEAR: an empty circle. Never a tick. */
    val CircleOutlined: ImageVector by lazy {
        icon(
            "CircleOutlined",
            "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2z" +
                "M12,20c-4.42,0 -8,-3.58 -8,-8s3.58,-8 8,-8 8,3.58 8,8 -3.58,8 -8,8z",
        )
    }

    /** UNAVAILABLE: a dashed circle, the check that was not made. */
    val CircleDashed: ImageVector by lazy {
        ImageVector
            .Builder("CircleDashed", 24.dp, 24.dp, 24f, 24f)
            .apply {
                val radius = 9f
                val segments = 8
                val step = 2 * PI / segments
                val sweep = step * 0.6
                path(
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Butt,
                ) {
                    repeat(segments) { i ->
                        val start = i * step - PI / 2
                        val end = start + sweep
                        moveTo(12f + radius * cos(start).toFloat(), 12f + radius * sin(start).toFloat())
                        arcTo(
                            horizontalEllipseRadius = radius,
                            verticalEllipseRadius = radius,
                            theta = 0f,
                            isMoreThanHalf = false,
                            isPositiveArc = true,
                            x1 = 12f + radius * cos(end).toFloat(),
                            y1 = 12f + radius * sin(end).toFloat(),
                        )
                    }
                }
            }.build()
    }

    /** UNRECOGNISED: a question mark in a circle. */
    val Unknown: ImageVector by lazy {
        icon(
            "Unknown",
            "M11,18h2v-2h-2v2zM12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2z" +
                "M12,20c-4.41,0 -8,-3.59 -8,-8s3.59,-8 8,-8 8,3.59 8,8 -3.59,8 -8,8z" +
                "M12,6c-2.21,0 -4,1.79 -4,4h2c0,-1.1 0.9,-2 2,-2s2,0.9 2,2c0,2 -3,1.75 -3,5h2c0,-2.25 3,-2.5 3,-5" +
                " 0,-2.21 -1.79,-4 -4,-4z",
        )
    }

    /** The stale badge: a clock face. */
    val Clock: ImageVector by lazy {
        icon(
            "Clock",
            "M11.99,2C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12S17.52,2 11.99,2z" +
                "M12,20c-4.42,0 -8,-3.58 -8,-8s3.58,-8 8,-8 8,3.58 8,8 -3.58,8 -8,8z" +
                "M12.5,7H11v6l5.25,3.15 0.75,-1.23 -4.5,-2.67z",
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
