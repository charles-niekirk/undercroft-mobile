package live.undercroft.core.settings

import live.undercroft.core.testing.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ApiKeyTest {
    private val id = "0123456789ab"
    private val secret = "f".repeat(64)
    private val valid = "uc_live_${id}_$secret"

    @Test
    fun wellFormedKeysParse() {
        assertEquals(valid, ApiKey.parse(valid)?.value)
        assertNotNull(ApiKey.parse(Fixtures.API_KEY))
    }

    @Test
    fun surroundingWhitespaceIsTrimmed() {
        assertEquals(valid, ApiKey.parse("  $valid\n")?.value)
    }

    // The API's own list of malformed keys (crates/undercroft-api/src/keys.rs), less the
    // trailing-space case, which Settings trims.
    @Test
    fun malformedKeysDoNotParse() {
        val malformed =
            listOf(
                "",
                "uc_live_",
                "uc_test_${id}_$secret",
                "${id}_$secret",
                "uc_live_$id$secret",
                "uc_live_${id}_${secret.drop(1)}",
                "uc_live_${id}_${secret}0",
                "uc_live_0123456789a_$secret",
                "uc_live_0123456789AB_$secret",
                "uc_live_${id}_${"F".repeat(64)}",
                "uc_live_${id}_${"f".repeat(63)}g",
                "uc_live_${id}_${secret.take(32)}_${secret.drop(33)}",
                "uc_live_${id}_${secret.take(32)} ${secret.drop(33)}",
            )
        for (text in malformed) assertNull(ApiKey.parse(text), text)
    }

    @Test
    fun theSecretNeverShows() {
        val key = ApiKey.parse(valid)!!
        assertEquals(id, key.publicId)
        assertEquals("uc_live_${id}_••••", key.masked)
        assertFalse(key.toString().contains(secret))
        assertFalse(key.masked.contains(secret))
    }
}
