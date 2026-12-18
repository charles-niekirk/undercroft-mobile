package live.undercroft.core.settings

import kotlinx.coroutines.test.runTest
import live.undercroft.core.testing.Fixtures
import platform.Security.errSecMissingEntitlement
import platform.Security.errSecNotAvailable
import kotlin.test.Ignore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The real Keychain, under a service of its own.
 *
 * Gap: `iosSimulatorArm64Test` runs a bare test executable in the simulator, with no app
 * bundle or entitlements, and the Keychain refuses it (`errSecNotAvailable`, -25291). So
 * the round trips are ignored here, and checked by hand in the app instead (save a key,
 * restart, and it is still there), as the PR's test plan records. What the runner can
 * check is that a refusal surfaces as a [KeychainException], never as a silent `null`.
 */
class KeychainSecretStoreTest {
    private val store = KeychainSecretStore(service = "live.undercroft.core.test", account = "api-key")

    @Test
    fun aKeychainRefusalIsAnError() =
        runTest {
            val refused =
                try {
                    store.write(Fixtures.API_KEY)
                    store.clear()
                    return@runTest // An app-hosted runner has a Keychain: the round trips cover it.
                } catch (e: KeychainException) {
                    e
                }
            assertTrue(refused.status == errSecNotAvailable || refused.status == errSecMissingEntitlement, "$refused")
            assertFailsWith<KeychainException> { store.read() }
        }

    @Ignore // Needs an app-hosted test runner; see the class comment.
    @Test
    fun aKeyRoundTripsAndSurvivesARestart() =
        runTest {
            store.write(Fixtures.API_KEY)
            assertEquals(Fixtures.API_KEY, store.read())
            assertEquals(Fixtures.API_KEY, KeychainSecretStore("live.undercroft.core.test", "api-key").read())
            store.clear()
        }

    @Ignore // Needs an app-hosted test runner; see the class comment.
    @Test
    fun aWriteReplacesTheKey() =
        runTest {
            val other = "uc_live_0123456789ab_${"f".repeat(64)}"
            store.write(Fixtures.API_KEY)
            store.write(other)
            assertEquals(other, store.read())
            store.clear()
        }

    @Ignore // Needs an app-hosted test runner; see the class comment.
    @Test
    fun clearRemovesTheKey() =
        runTest {
            store.write(Fixtures.API_KEY)
            store.clear()
            assertNull(store.read())
            store.clear()
        }
}
