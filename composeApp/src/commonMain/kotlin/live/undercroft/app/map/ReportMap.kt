package live.undercroft.app.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import live.undercroft.app.resources.Res
import live.undercroft.app.resources.map_attribution_fallback
import live.undercroft.app.resources.map_description
import live.undercroft.app.resources.map_description_shapes
import live.undercroft.app.resources.map_legend_count
import live.undercroft.app.resources.map_no_shapes
import live.undercroft.app.resources.map_point_building
import live.undercroft.app.resources.map_point_centroid
import live.undercroft.app.resources.map_point_unrecognised
import live.undercroft.app.ui.AppIcons
import live.undercroft.designsystem.UndercroftTheme
import live.undercroft.designsystem.severity.SeverityStyle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.maplibre.compose.camera.CameraFit
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.image
import org.maplibre.compose.expressions.value.LineCap
import org.maplibre.compose.expressions.value.SymbolAnchor
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.layers.FillLayer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.overlay.AttributionLinks
import org.maplibre.compose.overlay.attributions
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.compose.util.DpPadding
import org.maplibre.compose.util.MaplibreComposable
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position
import undercroft.client.model.CatchCard
import undercroft.client.model.Precision
import undercroft.client.model.Severity

/**
 * The report's map: its point, labelled with the precision, and each card's geometry styled by
 * severity (pattern, outline and icon as well as colour). A legend names each severity drawn,
 * and the base map's attribution is always shown under it.
 *
 * The map doesn't pan or zoom: it sits in the scrolling report, where a drag scrolls the page.
 * Previews and screenshots draw a still placeholder in its place, because MapLibre doesn't run
 * there.
 */
@Composable
internal fun ReportMap(
    point: LatLng,
    precision: Precision,
    cards: List<CatchCard>,
    modifier: Modifier = Modifier,
) {
    val shapes = remember(cards) { CardShapes.from(cards) }
    val pointLabel = stringResource(pointLabel(precision))
    val description =
        if (shapes.isEmpty()) {
            stringResource(Res.string.map_description, pointLabel)
        } else {
            pluralStringResource(Res.plurals.map_description_shapes, shapes.size, shapes.size, pointLabel)
        }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (LocalInspectionMode.current) {
            MapFrame(description, attributions = emptyList()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    PointMarker(precision, pointLabel)
                }
            }
        } else {
            LiveMap(point, precision, pointLabel, shapes, description)
        }
        Legend(shapes)
    }
}

/** The map's frame: the map, read out as [description], over its attribution. */
@Composable
private fun MapFrame(
    description: String,
    attributions: List<String>,
    map: @Composable () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(MapHeight)
                .clearAndSetSemantics { contentDescription = description },
        ) { map() }
        MapAttribution(attributions, Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

/** The MapLibre map, with OpenFreeMap's base map for the theme. */
@Composable
private fun LiveMap(
    point: LatLng,
    precision: Precision,
    pointLabel: String,
    shapes: List<CardShape>,
    description: String,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < DARK_LUMINANCE
    val badges = rememberSeverityBadges(shapes.map { it.severity }.toSet())
    val patterns = rememberPatterns()
    val state =
        rememberMapState(
            baseStyle = BaseStyle.Uri(if (dark) DARK_STYLE_URL else LIGHT_STYLE_URL),
            initialCameraPosition = CameraPosition(center = point.toPosition(), zoom = POINT_ZOOM),
        ) {
            CardShapes.drawnSeverities.forEach { severity ->
                val group = shapes.filter { it.severity == severity }
                if (group.isNotEmpty()) {
                    ShapeLayers(severity, group, patterns, badges.getValue(severity))
                }
            }
        }
    val bounds =
        remember(point, shapes) {
            shapes.fold(LatLngBounds.of(point)) { acc, shape -> acc + shape.bounds }.atLeast(MIN_FIT_DEGREES)
        }
    LaunchedEffect(state, bounds) {
        if (shapes.isNotEmpty()) {
            state.fitCameraToBounds(
                BoundingBox(bounds.west, bounds.south, bounds.east, bounds.north),
                CameraFit(fitPadding = DpPadding(FitPadding, FitPadding, FitPadding, FitPadding)),
            )
        }
    }
    MapFrame(description, state.style.attributions()) {
        MaplibreMap(
            state = state,
            interactions = MapInteractions.None,
            overlay = {
                PointMarker(
                    precision = precision,
                    label = pointLabel,
                    modifier = Modifier.placedAt(point.toPosition(), alignment = Alignment.BottomCenter),
                )
            },
        )
    }
}

/** One severity's shapes: pattern fill, dashed outline and line, and an icon on each. */
@Composable
@MaplibreComposable
private fun ShapeLayers(
    severity: Severity,
    shapes: List<CardShape>,
    patterns: Map<ShapeStyle, Painter>,
    badge: Painter,
) {
    val style = ShapeStyle.of(severity) ?: return
    val accent = UndercroftTheme.severityPalette.of(severity).accent
    val key = severity.value.lowercase()
    val geometries = rememberGeoJsonSource(GeoJsonData.JsonString(CardShapes.geometries(shapes)))
    val anchors = rememberGeoJsonSource(GeoJsonData.JsonString(CardShapes.anchors(shapes)))
    if (style.fill != FillPattern.None) {
        FillLayer(
            id = "cards-$key-fill",
            source = geometries,
            pattern = image(patterns.getValue(style), size = DpSize(PatternTileSize, PatternTileSize)),
            opacity = const(FILL_ALPHA),
        )
    }
    LineLayer(
        id = "cards-$key-line",
        source = geometries,
        color = const(accent),
        width = const(style.lineWidth),
        dasharray = style.dash?.let { const(it) },
        cap = const(if (style.roundCap) LineCap.Round else LineCap.Butt),
    )
    SymbolLayer(
        id = "cards-$key-icon",
        source = anchors,
        iconImage = image(badge, size = DpSize(BadgeSize, BadgeSize)),
        // Beside the anchor, not on it: a shape that holds the report's point (a flood zone
        // round the building) would otherwise have its icon hidden under the point's marker.
        iconAnchor = const(SymbolAnchor.Left),
        iconOffset = const(DpOffset(BadgeOffset, 0.dp)),
        iconAllowOverlap = const(true),
    )
}

/** Each pattern tile in its severity's accent colour. */
@Composable
private fun rememberPatterns(): Map<ShapeStyle, Painter> {
    val palette = UndercroftTheme.severityPalette
    return remember(palette) {
        CardShapes.drawnSeverities.associate { severity ->
            val style = ShapeStyle.of(severity)!!
            style to PatternTilePainter(style.fill, palette.of(severity).accent)
        }
    }
}

/** The icon badge for each severity in [severities]. */
@Composable
private fun rememberSeverityBadges(severities: Set<Severity>): Map<Severity, Painter> {
    val palette = UndercroftTheme.severityPalette
    val background = MaterialTheme.colorScheme.surface
    // Every drawn severity, so the composable calls stay the same whatever the report holds.
    val icons = CardShapes.drawnSeverities.associateWith { rememberVectorPainter(SeverityStyle.of(it).icon) }
    return remember(palette, background, severities) {
        severities.associateWith { severity ->
            SeverityBadgePainter(icons.getValue(severity), palette.of(severity).accent, background)
        }
    }
}

/** A severity icon in a ring of its colour, on the surface colour so it reads over the map. */
private class SeverityBadgePainter(
    private val icon: VectorPainter,
    private val accent: Color,
    private val background: Color,
) : Painter() {
    override val intrinsicSize: Size = Size.Unspecified

    override fun DrawScope.onDraw() {
        val radius = size.minDimension / 2
        drawCircle(background, radius)
        val ring = 2.dp.toPx()
        drawCircle(accent, radius - ring / 2, style = Stroke(ring))
        inset(size.minDimension * BADGE_ICON_INSET) {
            with(icon) { draw(size, colorFilter = ColorFilter.tint(accent)) }
        }
    }
}

/** The report's point: a dot under a label that says what the point is. */
@Composable
private fun PointMarker(
    precision: Precision,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            shadowElevation = 2.dp,
        ) {
            Row(
                Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (precision == Precision.BUILDING_UPRN) AppIcons.Place else AppIcons.Centre,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Text(label, style = MaterialTheme.typography.labelMedium)
            }
        }
        Box(Modifier.width(2.dp).height(6.dp).background(MaterialTheme.colorScheme.inverseSurface))
        Box(
            Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.inverseSurface)
                .padding(3.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.inverseOnSurface),
        )
    }
}

/**
 * The base map's attribution, always shown: the style's own once it has loaded, OpenFreeMap's
 * wording until then.
 */
@Composable
private fun MapAttribution(
    attributions: List<String>,
    modifier: Modifier = Modifier,
) {
    val style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (attributions.isEmpty()) {
        Text(stringResource(Res.string.map_attribution_fallback), modifier, style = style)
    } else {
        AttributionLinks(attributions, modifier, textStyle = style, breakWithinAttribution = true)
    }
}

/** Each severity drawn: its pattern and outline, icon, label, and how many checks. */
@Composable
private fun Legend(shapes: List<CardShape>) {
    if (shapes.isEmpty()) {
        Text(
            stringResource(Res.string.map_no_shapes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val counts = shapes.groupingBy { it.severity }.eachCount()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CardShapes.drawnSeverities.reversed().forEach { severity ->
            val count = counts[severity] ?: return@forEach
            LegendRow(severity, count)
        }
    }
}

@Composable
private fun LegendRow(
    severity: Severity,
    count: Int,
) {
    val shapeStyle = ShapeStyle.of(severity) ?: return
    val severityStyle = SeverityStyle.of(severity)
    val accent = UndercroftTheme.severityPalette.of(severity).accent
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(width = 32.dp, height = 20.dp)) { drawShapeSwatch(shapeStyle, accent) }
        Icon(severityStyle.icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Text(stringResource(severityStyle.label), style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.width(2.dp))
        Text(
            pluralStringResource(Res.plurals.map_legend_count, count, count),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun pointLabel(precision: Precision): StringResource =
    when (precision) {
        Precision.BUILDING_UPRN -> Res.string.map_point_building
        Precision.POSTCODE_CENTROID_ONLY -> Res.string.map_point_centroid
        Precision.UNRECOGNISED -> Res.string.map_point_unrecognised
    }

private fun LatLng.toPosition() = Position(longitude = longitude, latitude = latitude)

/** OpenFreeMap's styles: no key, and the only call the app makes beyond Undercroft (and Ofcom's logo). */
private const val LIGHT_STYLE_URL = "https://tiles.openfreemap.org/styles/positron"
private const val DARK_STYLE_URL = "https://tiles.openfreemap.org/styles/dark"

private val MapHeight = 240.dp
private val FitPadding = 48.dp
private val BadgeSize = 24.dp

/** How far right of its anchor a badge starts: clear of the point marker's dot. */
private val BadgeOffset = 10.dp
private const val POINT_ZOOM = 15.0

/** The smallest area the camera fits, about 300 m north to south. */
private const val MIN_FIT_DEGREES = 0.003
private const val DARK_LUMINANCE = 0.5f
private const val BADGE_ICON_INSET = 0.2f
