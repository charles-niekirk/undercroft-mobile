package live.undercroft.app.card

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** One line of a card's `details`, flattened for the generic renderer. */
internal sealed interface DetailRow {
    /** How deeply nested the line is: 0 at the top level. */
    val depth: Int

    /** A heading for a nested object or list. */
    data class Group(
        override val depth: Int,
        val label: DetailLabel,
    ) : DetailRow

    /** A label and its value. */
    data class Entry(
        override val depth: Int,
        val label: DetailLabel,
        val value: DetailValue,
    ) : DetailRow
}

/** What a [DetailRow] is called: a field name, or the position of an item in a list. */
internal sealed interface DetailLabel {
    /** A field name, tidied for reading ("flood_zone" becomes "Flood zone"). */
    data class Field(
        val text: String,
    ) : DetailLabel

    /** The [number]th item (from 1) of a list of objects or lists. */
    data class Item(
        val number: Int,
    ) : DetailLabel
}

/** A value in a [DetailRow.Entry]. Words for [Flag], [Empty] and [Missing] come from resources. */
internal sealed interface DetailValue {
    /** Text or a number, exactly as the API sent it. */
    data class Text(
        val text: String,
    ) : DetailValue

    data class Flag(
        val value: Boolean,
    ) : DetailValue

    /** An empty object or list. */
    data object Empty : DetailValue

    /** A JSON `null`. */
    data object Missing : DetailValue
}

/** Nesting deeper than this is shown as the JSON it is, so a strange shape can't run away. */
internal const val MAX_DETAIL_DEPTH = 5

/**
 * Flattens a card's `details`, whatever its shape, into lines in the order the API sent them:
 * objects and lists of objects become headings with their contents indented beneath, and
 * scalars (and lists of scalars, joined with commas) become label and value lines.
 */
internal fun flattenDetails(details: Map<String, JsonElement>?): List<DetailRow> =
    buildList {
        details?.forEach { (key, element) -> addElement(0, DetailLabel.Field(humaniseKey(key)), element) }
    }

private fun MutableList<DetailRow>.addElement(
    depth: Int,
    label: DetailLabel,
    element: JsonElement,
) {
    when {
        element is JsonNull -> {
            add(DetailRow.Entry(depth, label, DetailValue.Missing))
        }

        element is JsonPrimitive -> {
            add(DetailRow.Entry(depth, label, element.toValue()))
        }

        depth >= MAX_DETAIL_DEPTH -> {
            add(DetailRow.Entry(depth, label, DetailValue.Text(element.toString())))
        }

        element is JsonObject -> {
            if (element.isEmpty()) {
                add(DetailRow.Entry(depth, label, DetailValue.Empty))
            } else {
                add(DetailRow.Group(depth, label))
                element.forEach { (key, child) -> addElement(depth + 1, DetailLabel.Field(humaniseKey(key)), child) }
            }
        }

        element is JsonArray -> {
            addList(depth, label, element)
        }
    }
}

private fun MutableList<DetailRow>.addList(
    depth: Int,
    label: DetailLabel,
    list: JsonArray,
) {
    when {
        list.isEmpty() -> {
            add(DetailRow.Entry(depth, label, DetailValue.Empty))
        }

        list.all { it is JsonPrimitive && it !is JsonNull } -> {
            val text = list.joinToString(", ") { (it as JsonPrimitive).content }
            add(DetailRow.Entry(depth, label, DetailValue.Text(text)))
        }

        else -> {
            add(DetailRow.Group(depth, label))
            list.forEachIndexed { index, item -> addElement(depth + 1, DetailLabel.Item(index + 1), item) }
        }
    }
}

private fun JsonPrimitive.toValue(): DetailValue =
    if (isString) {
        DetailValue.Text(content)
    } else {
        // Numbers keep the digits the API sent (61.2 stays 61.2); true and false become Yes and No.
        when (content) {
            "true" -> DetailValue.Flag(true)
            "false" -> DetailValue.Flag(false)
            else -> DetailValue.Text(content)
        }
    }

/** A field name for reading: underscores and hyphens become spaces, and the first letter is capital. */
internal fun humaniseKey(key: String): String {
    val spaced = key.replace('_', ' ').replace('-', ' ').trim()
    return spaced.replaceFirstChar { it.uppercaseChar() }
}
