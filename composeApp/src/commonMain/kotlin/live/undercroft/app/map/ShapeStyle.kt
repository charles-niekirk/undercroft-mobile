package live.undercroft.app.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import undercroft.client.model.Severity

/**
 * How a card's shape is drawn for its severity: a fill pattern and an outline dash, on top of
 * the severity's colour and icon. Each severity differs in all of them, so a shape never rests
 * on colour alone (the legend pairs each with the severity's label).
 */
internal enum class ShapeStyle(
    val fill: FillPattern,
    /** Dash and gap lengths in line widths, as MapLibre's `line-dasharray` takes them. Null is solid. */
    val dash: List<Float>?,
    val lineWidth: Dp,
    /** Round line ends, which turn short dashes into dots. */
    val roundCap: Boolean = false,
) {
    Red(FillPattern.CrossHatch, dash = null, lineWidth = 3.dp),
    Amber(FillPattern.Diagonal, dash = listOf(3f, 1.5f), lineWidth = 2.5.dp),
    Info(FillPattern.Dots, dash = listOf(0.1f, 2f), lineWidth = 2.5.dp, roundCap = true),
    Clear(FillPattern.None, dash = listOf(5f, 2f), lineWidth = 1.5.dp),
    Unrecognised(FillPattern.Horizontal, dash = listOf(2f, 2f), lineWidth = 2.dp),
    ;

    companion object {
        /** Null for UNAVAILABLE, which the map never draws. */
        fun of(severity: Severity): ShapeStyle? =
            when (severity) {
                Severity.RED -> Red
                Severity.AMBER -> Amber
                Severity.INFO -> Info
                Severity.CLEAR -> Clear
                Severity.UNRECOGNISED -> Unrecognised
                Severity.UNAVAILABLE -> null
            }
    }
}

/** A fill pattern, drawn as one square tile that repeats without seams. */
internal enum class FillPattern {
    /** Crossed diagonals. */
    CrossHatch,

    /** Rising diagonal stripes. */
    Diagonal,

    /** A dot per tile. */
    Dots,

    /** Horizontal stripes. */
    Horizontal,

    /** No fill: the outline only. */
    None,
}

/** The pattern tile's side. */
internal val PatternTileSize: Dp = 8.dp

/** Draws one tile of [pattern] in [color], a [side]-wide square at [topLeft]. */
internal fun DrawScope.drawPatternTile(
    pattern: FillPattern,
    color: Color,
    topLeft: Offset = Offset.Zero,
    side: Float = size.minDimension,
) {
    val (x, y) = topLeft
    val stroke = 1.dp.toPx()
    when (pattern) {
        FillPattern.CrossHatch -> {
            // Corner-to-corner lines meet the next tile's, so the hatch runs on.
            drawLine(color, Offset(x, y), Offset(x + side, y + side), stroke)
            drawLine(color, Offset(x, y + side), Offset(x + side, y), stroke)
        }

        FillPattern.Diagonal -> {
            drawLine(color, Offset(x, y + side), Offset(x + side, y), stroke)
        }

        FillPattern.Dots -> {
            drawCircle(color, radius = 1.25.dp.toPx(), center = Offset(x + side / 2, y + side / 2))
        }

        FillPattern.Horizontal -> {
            drawLine(color, Offset(x, y + side / 2), Offset(x + side, y + side / 2), stroke)
        }

        // The outline alone marks the shape.
        FillPattern.None -> {}
    }
}

/** A painter of one pattern tile, for MapLibre's `fill-pattern`. */
internal class PatternTilePainter(
    private val pattern: FillPattern,
    private val color: Color,
) : Painter() {
    override val intrinsicSize: Size = Size.Unspecified

    override fun DrawScope.onDraw() = drawPatternTile(pattern, color)

    override fun equals(other: Any?) = other is PatternTilePainter && other.pattern == pattern && other.color == color

    override fun hashCode() = pattern.hashCode() * 31 + color.hashCode()
}

/**
 * Draws a legend swatch for [style]: the pattern tiled over this scope with the shape's dashed
 * outline around it, as the map draws a polygon.
 */
internal fun DrawScope.drawShapeSwatch(
    style: ShapeStyle,
    color: Color,
) {
    val tile = PatternTileSize.toPx()
    clipRect {
        var y = 0f
        while (y < size.height) {
            var x = 0f
            while (x < size.width) {
                drawPatternTile(style.fill, color.copy(alpha = FILL_ALPHA), Offset(x, y), tile)
                x += tile
            }
            y += tile
        }
    }
    val width = style.lineWidth.toPx()
    val effect = style.dash?.let { dash -> PathEffect.dashPathEffect(dash.map { it * width }.toFloatArray()) }
    drawRect(
        color = color,
        topLeft = Offset(width / 2, width / 2),
        size = Size(size.width - width, size.height - width),
        style =
            Stroke(
                width = width,
                pathEffect = effect,
                cap = if (style.roundCap) StrokeCap.Round else StrokeCap.Butt,
            ),
    )
}

/** How opaque a shape's fill pattern is, so the base map shows through. */
internal const val FILL_ALPHA = 0.85f
