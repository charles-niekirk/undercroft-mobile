package live.undercroft.core.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import live.undercroft.core.testing.Fixtures
import okio.Path.Companion.toOkioPath
import java.io.File
import java.nio.file.Files
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The store's encryption and storage, on the host JVM. The host has no Android Keystore,
 * so a software AES key stands in for it; the Keystore key itself is checked by hand on
 * a device (the key survives an app restart), as the PR's test plan records.
 */
class KeystoreSecretStoreTest {
    private val dir: File = Files.createTempDirectory("secrets").toFile()
    private val file = dir.resolve("datastore/${KeystoreSecretStore.FILE_NAME}")
    private val scopes = mutableListOf<CoroutineScope>()
    private val aesKey = softwareKey()

    @AfterTest
    fun cleanUp() {
        runBlocking { closeStores() }
        dir.deleteRecursively()
    }

    // DataStore allows one instance per file at a time, so each "restart" closes the last.
    private suspend fun store(key: SecretKey = aesKey): KeystoreSecretStore {
        closeStores()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob()).also(scopes::add)
        val dataStore = PreferenceDataStoreFactory.createWithPath(scope = scope, produceFile = { file.toOkioPath() })
        return KeystoreSecretStore(dataStore) { key }
    }

    // DataStore frees its file only once its scope has completed, so cancelling isn't enough.
    private suspend fun closeStores() {
        scopes.forEach { it.coroutineContext.job.cancelAndJoin() }
        scopes.clear()
    }

    @Test
    fun nothingStoredReadsAsNull() =
        runTest {
            assertNull(store().read())
        }

    @Test
    fun aKeyRoundTripsAndSurvivesARestart() =
        runTest {
            store().write(Fixtures.API_KEY)
            assertEquals(Fixtures.API_KEY, store().read())
        }

    @Test
    fun theFileHoldsOnlyCiphertext() =
        runTest {
            val secret = "uc_live_0123456789ab_${"c0ffee".repeat(10)}abcd"
            store().write(secret)
            val bytes = file.readBytes().decodeToString(throwOnInvalidSequence = false)
            assertTrue(file.length() > 0)
            assertFalse(bytes.contains("uc_live_"))
            assertFalse(bytes.contains("c0ffee"))
        }

    @Test
    fun eachWriteUsesAFreshIv() =
        runTest {
            val store = store()
            store.write(Fixtures.API_KEY)
            val first = file.readBytes()
            store.write(Fixtures.API_KEY)
            assertFalse(first.contentEquals(file.readBytes()))
            assertEquals(Fixtures.API_KEY, store.read())
        }

    @Test
    fun aWriteReplacesTheKey() =
        runTest {
            val other = "uc_live_0123456789ab_${"f".repeat(64)}"
            store().write(Fixtures.API_KEY)
            store().write(other)
            assertEquals(other, store().read())
        }

    @Test
    fun clearRemovesTheKey() =
        runTest {
            store().write(Fixtures.API_KEY)
            store().clear()
            assertNull(store().read())
        }

    // A backup restored to another device, or a Keystore key that was replaced.
    @Test
    fun ciphertextFromAnotherKeyReadsAsNull() =
        runTest {
            store().write(Fixtures.API_KEY)
            assertNull(store(key = softwareKey()).read())
        }

    private fun softwareKey(): SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
}
