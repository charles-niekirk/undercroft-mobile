package live.undercroft.app.map

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.put
import undercroft.client.model.CatchCard
import undercroft.client.model.Severity

/** A WGS84 position. */
internal data class LatLng(
    val latitude: Double,
    val longitude: Double,
)

/** A WGS84 box, west to east and south to north. */
internal data class LatLngBounds(
    val west: Double,
    val south: Double,
    val east: Double,
    val north: Double,
) {
    operator fun plus(other: LatLngBounds) =
        LatLngBounds(
            west = minOf(west, other.west),
            south = minOf(south, other.south),
            east = maxOf(east, other.east),
            north = maxOf(north, other.north),
        )

    val centre: LatLng get() = LatLng((south + north) / 2, (west + east) / 2)

    /**
     * These bounds, grown about their centre to at least [degrees] across each way, so a fit to
     * a tiny shape doesn't zoom in past the street.
     */
    fun atLeast(degrees: Double): LatLngBounds {
        val halfWidth = maxOf(east - west, degrees) / 2
        val halfHeight = maxOf(north - south, degrees) / 2
        val (latitude, longitude) = centre
        return LatLngBounds(longitude - halfWidth, latitude - halfHeight, longitude + halfWidth, latitude + halfHeight)
    }

    companion object {
        fun of(point: LatLng) = LatLngBounds(point.longitude, point.latitude, point.longitude, point.latitude)

        fun of(points: List<LatLng>): LatLngBounds = points.map(::of).reduce(LatLngBounds::plus)
    }
}

/**
 * A card's `geometry`, ready to draw: the GeoJSON as the API sent it, the point its severity
 * icon sits on, and its bounds.
 */
internal data class CardShape(
    val cardId: String,
    val severity: Severity,
    val geometry: JsonObject,
    val anchor: LatLng,
    val bounds: LatLngBounds,
)

/** Turns cards' geometries into shapes the report map draws, and GeoJSON for its sources. */
internal object CardShapes {
    /**
     * The severities the map draws, in drawing order: the most serious last, so on top.
     * UNAVAILABLE is "not checked", so nothing of it is drawn even if a geometry came with it.
     */
    val drawnSeverities: List<Severity> =
        listOf(Severity.UNRECOGNISED, Severity.CLEAR, Severity.INFO, Severity.AMBER, Severity.RED)

    /**
     * The shapes of [cards] that have a geometry the map can draw. A card with no geometry, an
     * UNAVAILABLE card, or a geometry that isn't valid WGS84 GeoJSON is left out.
     */
    fun from(cards: List<CatchCard>): List<CardShape> =
        cards.mapNotNull { card ->
            if (card.severity !in drawnSeverities) return@mapNotNull null
            val geometry = card.geometry?.let(::JsonObject) ?: return@mapNotNull null
            val parts = parse(geometry) ?: return@mapNotNull null
            CardShape(
                cardId = card.id,
                severity = card.severity,
                geometry = geometry,
                anchor = anchorOf(parts),
                bounds = LatLngBounds.of(parts.flatten()),
            )
        }

    /** A GeoJSON FeatureCollection of the shapes' geometries, each feature with its card's id. */
    fun geometries(shapes: List<CardShape>): String = featureCollection(shapes) { it.geometry }

    /** A GeoJSON FeatureCollection of points, one per shape, where its severity icon goes. */
    fun anchors(shapes: List<CardShape>): String =
        featureCollection(shapes) { shape ->
            buildJsonObject {
                put("type", "Point")
                put("coordinates", position(shape.anchor))
            }
        }

    private fun featureCollection(
        shapes: List<CardShape>,
        geometry: (CardShape) -> JsonObject,
    ): String =
        buildJsonObject {
            put("type", "FeatureCollection")
            put(
                "features",
                buildJsonArray {
                    shapes.forEach { shape ->
                        add(
                            buildJsonObject {
                                put("type", "Feature")
                                put("geometry", geometry(shape))
                                put("properties", buildJsonObject { put("card_id", shape.cardId) })
                            },
                        )
                    }
                },
            )
        }.toString()

    private fun position(point: LatLng) =
        buildJsonArray {
            add(JsonPrimitive(point.longitude))
            add(JsonPrimitive(point.latitude))
        }

    /** A geometry's kind, and its parts: each part a list of positions. */
    private class Parts(
        val type: String,
        val parts: List<List<LatLng>>,
    ) {
        fun flatten() = parts.flatten()
    }

    /** Null when [geometry] isn't a GeoJSON geometry with at least one valid position. */
    private fun parse(geometry: JsonObject): Parts? {
        val type = (geometry["type"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return null
        val parts: List<List<LatLng>> =
            when (type) {
                "Point" -> {
                    listOfNotNull(positionOf(geometry["coordinates"])?.let(::listOf))
                }

                "MultiPoint", "LineString" -> {
                    listOfNotNull(positionsOf(geometry["coordinates"]))
                }

                "MultiLineString" -> {
                    partsOf(geometry["coordinates"]) ?: return null
                }

                // A polygon's first ring is its outline; holes don't move the icon or the bounds.
                "Polygon" -> {
                    partsOf(geometry["coordinates"])?.take(1) ?: return null
                }

                "MultiPolygon" -> {
                    polygonsOf(geometry["coordinates"]) ?: return null
                }

                "GeometryCollection" -> {
                    val members =
                        (geometry["geometries"] as? JsonArray)?.mapNotNull {
                            (it as? JsonObject)?.let(::parse)
                        }
                    // The icon goes on the first member, so its parts come first.
                    members?.flatMap { it.parts }.orEmpty()
                }

                else -> {
                    return null
                }
            }
        if (parts.isEmpty() || parts.any { it.isEmpty() }) return null
        return Parts(type, parts)
    }

    private fun positionOf(element: JsonElement?): LatLng? {
        val array = element as? JsonArray ?: return null
        if (array.size < 2) return null
        val longitude = (array[0] as? JsonPrimitive)?.takeUnless { it is JsonNull || it.isString }?.doubleOrNull
        val latitude = (array[1] as? JsonPrimitive)?.takeUnless { it is JsonNull || it.isString }?.doubleOrNull
        if (longitude == null || latitude == null) return null
        if (longitude !in -180.0..180.0 || latitude !in -90.0..90.0) return null
        return LatLng(latitude, longitude)
    }

    private fun positionsOf(element: JsonElement?): List<LatLng>? {
        val array = element as? JsonArray ?: return null
        val positions = array.map { positionOf(it) ?: return null }
        return positions.ifEmpty { null }
    }

    private fun partsOf(element: JsonElement?): List<List<LatLng>>? {
        val array = element as? JsonArray ?: return null
        val parts = array.map { positionsOf(it) ?: return null }
        return parts.ifEmpty { null }
    }

    private fun polygonsOf(element: JsonElement?): List<List<LatLng>>? {
        val array = element as? JsonArray ?: return null
        val outlines = array.map { partsOf(it)?.first() ?: return null }
        return outlines.ifEmpty { null }
    }

    /**
     * Where a shape's severity icon goes: a point on itself, the middle vertex of its first
     * line, or the middle of its first outline's bounds.
     */
    private fun anchorOf(parts: Parts): LatLng {
        val first = parts.parts.first()
        return when (parts.type) {
            "Point", "MultiPoint" -> first.first()
            "LineString", "MultiLineString" -> first[first.size / 2]
            else -> if (first.size == 1) first.first() else LatLngBounds.of(first).centre
        }
    }
}
