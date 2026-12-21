package live.undercroft.app.address

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.serialization.json.Json
import live.undercroft.core.address.AddressLookup
import live.undercroft.core.address.AddressRepository
import undercroft.client.model.AddressList

/**
 * An [AddressRepository] the test drives: each call waits until the test answers it with
 * [answer], and is recorded. A call whose caller was cancelled is marked [Call.cancelled].
 */
internal class FakeAddressRepository : AddressRepository {
    class Call(
        val postcode: String,
    ) {
        val answer = CompletableDeferred<AddressLookup>()
        var cancelled = false
    }

    val calls = mutableListOf<Call>()
    val last: Call get() = calls.last()

    override suspend fun addresses(postcode: String): AddressLookup {
        val call = Call(postcode).also { calls += it }
        try {
            return call.answer.await()
        } catch (cancellation: CancellationException) {
            call.cancelled = true
            throw cancellation
        }
    }

    fun answer(lookup: AddressLookup) {
        last.answer.complete(lookup)
    }
}

/** A fictional list, decoded from JSON as the app receives it. */
internal fun testAddressList(): AddressList =
    Json.decodeFromString(
        AddressList.serializer(),
        """
        {
          "postcode": "ZZ1 1ZZ",
          "country": "ENGLAND",
          "centre": {"wgs84": {"latitude": 51.5, "longitude": -1.5}},
          "addresses": [
            {"uprn": "900000000001", "address": ["Flat 1", "1 Example Street"], "energy_band": "C",
             "uprn_confidence": "LOWER", "precision": "BUILDING_UPRN"},
            {"uprn": "900000000004", "precision": "BUILDING_UPRN"},
            {"address": ["Flat 4", "1 Example Street"], "precision": "POSTCODE_CENTROID_ONLY"}
          ],
          "sources": [{"source": "EPC", "unavailable_reason": "UPSTREAM_ERROR"}, {"source": "ONSUD"}],
          "attributions": [{"text": "Contains fictional data."}]
        }
        """.trimIndent(),
    )
