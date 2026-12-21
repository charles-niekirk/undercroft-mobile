package live.undercroft.app.search

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Rule 8: nav keys carry only a postcode, a UPRN or a saved-report id, never address text or
 * report data. The saved form is what survives process death, so it is what these check.
 */
class SearchNavKeysTest {
    private val json =
        Json {
            serializersModule = SearchNavKeys.serializersModule
            // Defaults included, so a field that is `null` today still shows up in the output.
            encodeDefaults = true
        }
    private val navKey = PolymorphicSerializer(NavKey::class)

    private fun saved(key: NavKey): JsonObject =
        json.encodeToString(navKey, key).let(json::parseToJsonElement).jsonObject

    @Test
    fun theAddressPickerKeyHoldsOnlyThePostcode() {
        val saved = saved(AddressPickerKey("ZZ1 1ZZ"))
        assertEquals(setOf("type", "postcode"), saved.keys)
        assertEquals("ZZ1 1ZZ", saved.getValue("postcode").jsonPrimitive.content)
    }

    @Test
    fun theReportKeyHoldsOnlyThePostcodeAndUprn() {
        val saved = saved(ReportKey("ZZ1 1ZZ", "900000000001"))
        assertEquals(setOf("type", "postcode", "uprn"), saved.keys)
        assertEquals("ZZ1 1ZZ", saved.getValue("postcode").jsonPrimitive.content)
        // A string, never a number.
        assertEquals("900000000001", saved.getValue("uprn").jsonPrimitive.content)
        assertEquals(true, saved.getValue("uprn").jsonPrimitive.isString)
    }

    @Test
    fun theSearchHomeKeyHoldsNothing() {
        assertEquals(setOf("type"), saved(SearchHome).keys)
    }

    /** A field added with a default would be left out of the JSON above, so check the shape too. */
    @Test
    fun noKeyHasAFieldBeyondThePostcodeAndUprn() {
        assertEquals(listOf("postcode"), AddressPickerKey.serializer().descriptor.fieldNames())
        assertEquals(listOf("postcode", "uprn"), ReportKey.serializer().descriptor.fieldNames())
        assertEquals(emptyList(), SearchHome.serializer().descriptor.fieldNames())
    }

    private fun SerialDescriptor.fieldNames(): List<String> = List(elementsCount, ::getElementName)

    @Test
    fun savedKeysComeBackEqual() {
        listOf(SearchHome, AddressPickerKey("ZZ1 1ZZ"), ReportKey("ZZ1 1ZZ"), ReportKey("ZZ1 1ZZ", "900000000001"))
            .forEach { key ->
                assertEquals(key, json.decodeFromString(navKey, json.encodeToString(navKey, key)))
            }
    }
}
