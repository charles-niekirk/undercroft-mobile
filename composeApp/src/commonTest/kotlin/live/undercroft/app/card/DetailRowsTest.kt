package live.undercroft.app.card

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

class DetailRowsTest {
    private fun rows(json: String) = flattenDetails(Json.parseToJsonElement(json) as JsonObject)

    private fun field(text: String) = DetailLabel.Field(text)

    @Test
    fun noDetailsGiveNoRows() {
        assertEquals(emptyList(), flattenDetails(null))
        assertEquals(emptyList(), flattenDetails(emptyMap()))
    }

    @Test
    fun scalarsKeepTheirOrderAndTheDigitsTheApiSent() {
        val result = rows("""{"flood_zone": "FZ3", "total": 42, "at_point_db": 61.2, "gigabit_capable": true}""")
        assertEquals(
            listOf(
                DetailRow.Entry(0, field("Flood zone"), DetailValue.Text("FZ3")),
                DetailRow.Entry(0, field("Total"), DetailValue.Text("42")),
                DetailRow.Entry(0, field("At point db"), DetailValue.Text("61.2")),
                DetailRow.Entry(0, field("Gigabit capable"), DetailValue.Flag(true)),
            ),
            result,
        )
    }

    @Test
    fun aNumberedStringIsTextNotAFlag() {
        assertEquals(
            listOf(DetailRow.Entry(0, field("Answer"), DetailValue.Text("true"))),
            rows("""{"answer": "true"}"""),
        )
    }

    @Test
    fun nestedObjectsBecomeIndentedGroups() {
        val result = rows("""{"road": {"result": "LEVEL", "inner": {"max_db": 66.0}}, "rail": {}}""")
        assertEquals(
            listOf(
                DetailRow.Group(0, field("Road")),
                DetailRow.Entry(1, field("Result"), DetailValue.Text("LEVEL")),
                DetailRow.Group(1, field("Inner")),
                DetailRow.Entry(2, field("Max db"), DetailValue.Text("66.0")),
                DetailRow.Entry(0, field("Rail"), DetailValue.Empty),
            ),
            result,
        )
    }

    @Test
    fun listsOfScalarsAreJoinedOnOneLine() {
        assertEquals(
            listOf(DetailRow.Entry(0, field("Flood sources"), DetailValue.Text("river, sea"))),
            rows("""{"flood_sources": ["river", "sea"]}"""),
        )
    }

    @Test
    fun listsOfObjectsAreNumberedFromOne() {
        val result = rows("""{"by_category": [{"count": 18}, {"count": 14}]}""")
        assertEquals(
            listOf(
                DetailRow.Group(0, field("By category")),
                DetailRow.Group(1, DetailLabel.Item(1)),
                DetailRow.Entry(2, field("Count"), DetailValue.Text("18")),
                DetailRow.Group(1, DetailLabel.Item(2)),
                DetailRow.Entry(2, field("Count"), DetailValue.Text("14")),
            ),
            result,
        )
    }

    @Test
    fun emptyListsAndNullsSayNoneAndNotGiven() {
        assertEquals(
            listOf(
                DetailRow.Entry(0, field("Origins"), DetailValue.Empty),
                DetailRow.Entry(0, field("Note"), DetailValue.Missing),
            ),
            rows("""{"origins": [], "note": null}"""),
        )
    }

    @Test
    fun aListWithANullIsNotJoined() {
        val result = rows("""{"values": [1, null]}""")
        assertEquals(
            listOf(
                DetailRow.Group(0, field("Values")),
                DetailRow.Entry(1, DetailLabel.Item(1), DetailValue.Text("1")),
                DetailRow.Entry(1, DetailLabel.Item(2), DetailValue.Missing),
            ),
            result,
        )
    }

    @Test
    fun nestingPastTheLimitIsShownAsJson() {
        val result = rows("""{"a": {"b": {"c": {"d": {"e": {"f": {"g": 1}}}}}}}""")
        val last = result.last() as DetailRow.Entry
        assertEquals(MAX_DETAIL_DEPTH, last.depth)
        assertEquals(DetailValue.Text("""{"g":1}"""), last.value)
    }

    @Test
    fun keysAreTidiedForReading() {
        assertEquals("Flood zone", humaniseKey("flood_zone"))
        assertEquals("Best down mbit", humaniseKey("best-down-mbit"))
        assertEquals("Uprn", humaniseKey("uprn"))
    }
}
