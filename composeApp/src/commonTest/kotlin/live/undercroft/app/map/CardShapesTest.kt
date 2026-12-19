package live.undercroft.app.map

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import live.undercroft.app.report.TestReports
import undercroft.client.model.CatchCard
import undercroft.client.model.Category
import undercroft.client.model.Severity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CardShapesTest {
    private fun card(
        id: String,
        severity: Severity = Severity.RED,
        geometry: String?,
    ): CatchCard =
        TestReports
            .card(id, Category.FLOOD_RISK, severity)
            .copy(geometry = geometry?.let { Json.parseToJsonElement(it).jsonObject })

    private val square =
        """{"type":"Polygon","coordinates":[[[-1.5012,51.4995],[-1.4988,51.4995],[-1.4988,51.5008],[-1.5012,51.5008],[-1.5012,51.4995]]]}"""

    @Test
    fun polygonGetsItsBoundsAndAnIconInTheMiddle() {
        val shape = CardShapes.from(listOf(card("flood.zone", geometry = square))).single()

        assertEquals("flood.zone", shape.cardId)
        assertEquals(Severity.RED, shape.severity)
        assertEquals(LatLngBounds(-1.5012, 51.4995, -1.4988, 51.5008), shape.bounds)
        assertEquals(51.50015, shape.anchor.latitude, 1e-9)
        assertEquals(-1.5, shape.anchor.longitude, 1e-9)
    }

    @Test
    fun pointLineAndMultiPolygonAnchors() {
        val shapes =
            CardShapes.from(
                listOf(
                    card("a.point", geometry = """{"type":"Point","coordinates":[-1.5,51.5]}"""),
                    card(
                        "a.line",
                        geometry = """{"type":"LineString","coordinates":[[-1.0,51.0],[-1.1,51.1],[-1.2,51.2]]}""",
                    ),
                    card(
                        "a.multi",
                        geometry =
                            """{"type":"MultiPolygon","coordinates":[""" +
                                """[[[0,0],[2,0],[2,2],[0,2],[0,0]]],[[[10,10],[11,10],[11,11],[10,10]]]]}""",
                    ),
                ),
            )

        assertEquals(LatLng(51.5, -1.5), shapes[0].anchor)
        assertEquals(LatLng(51.1, -1.1), shapes[1].anchor)
        assertEquals(LatLng(1.0, 1.0), shapes[2].anchor)
        assertEquals(LatLngBounds(0.0, 0.0, 11.0, 11.0), shapes[2].bounds)
    }

    @Test
    fun leavesOutCardsItCannotDraw() {
        val shapes =
            CardShapes.from(
                listOf(
                    card("no.geometry", geometry = null),
                    // UNAVAILABLE is "not checked": never drawn, whatever came with it.
                    card("not.checked", Severity.UNAVAILABLE, geometry = square),
                    card("bad.type", geometry = """{"type":"Circle","coordinates":[-1.5,51.5]}"""),
                    card("out.of.range", geometry = """{"type":"Point","coordinates":[200,51.5]}"""),
                    card("not.numbers", geometry = """{"type":"Point","coordinates":["-1.5","51.5"]}"""),
                    card("empty", geometry = """{"type":"LineString","coordinates":[]}"""),
                    card("drawn", Severity.CLEAR, geometry = """{"type":"Point","coordinates":[-1.5,51.5]}"""),
                ),
            )

        assertEquals(listOf("drawn"), shapes.map { it.cardId })
    }

    @Test
    fun unrecognisedSeverityIsDrawnInItsOwnStyleNeverClears() {
        val shape =
            CardShapes
                .from(listOf(card("new.kind", Severity.UNRECOGNISED, geometry = square)))
                .single()

        assertEquals(ShapeStyle.Unrecognised, ShapeStyle.of(shape.severity))
    }

    @Test
    fun everyDrawnSeverityHasItsOwnPatternAndDash() {
        val styles = CardShapes.drawnSeverities.map { ShapeStyle.of(it)!! }

        assertEquals(styles.size, styles.map { it.fill }.toSet().size)
        assertEquals(styles.size, styles.map { it.dash }.toSet().size)
        assertEquals(null, ShapeStyle.of(Severity.UNAVAILABLE))
        // RED is drawn last, on top.
        assertEquals(Severity.RED, CardShapes.drawnSeverities.last())
    }

    @Test
    fun geoJsonCarriesTheGeometryAndCardIds() {
        val shapes = CardShapes.from(listOf(card("flood.zone", geometry = square)))

        val geometries = Json.parseToJsonElement(CardShapes.geometries(shapes)).jsonObject
        val feature =
            geometries
                .getValue("features")
                .jsonArray
                .single()
                .jsonObject
        assertEquals("FeatureCollection", geometries.getValue("type").jsonPrimitive.content)
        assertEquals(Json.parseToJsonElement(square), feature.getValue("geometry"))
        assertEquals(
            "flood.zone",
            feature
                .getValue("properties")
                .jsonObject
                .getValue("card_id")
                .jsonPrimitive.content,
        )

        val anchor =
            Json
                .parseToJsonElement(CardShapes.anchors(shapes))
                .jsonObject
                .getValue("features")
                .jsonArray
                .single()
                .jsonObject
                .getValue("geometry") as JsonObject
        assertEquals("Point", anchor.getValue("type").jsonPrimitive.content)
        assertTrue(anchor.getValue("coordinates").jsonArray.size == 2)
    }

    @Test
    fun boundsGrowToAMinimumAboutTheirCentre() {
        val tiny = LatLngBounds(-1.5001, 51.4999, -1.4999, 51.5001).atLeast(0.003)
        assertEquals(-1.5015, tiny.west, 1e-9)
        assertEquals(51.4985, tiny.south, 1e-9)
        assertEquals(-1.4985, tiny.east, 1e-9)
        assertEquals(51.5015, tiny.north, 1e-9)

        val large = LatLngBounds(0.0, 0.0, 1.0, 1.0)
        assertEquals(large, large.atLeast(0.003))
    }
}
