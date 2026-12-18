package live.undercroft.core.settings

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.byteArrayPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okio.Path.Companion.toOkioPath
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The Android [SecretStore]: AES-256-GCM, with the key in the Android Keystore (it never
 * leaves the secure hardware, and needs no user authentication), and the IV and ciphertext
 * in their own DataStore file. That file is excluded from backup and device transfer; a
 * restored copy couldn't be decrypted anyway, because the Keystore key stays behind.
 *
 * `androidx.security-crypto` is deprecated, so this is written by hand.
 */
class KeystoreSecretStore internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val secretKey: () -> SecretKey,
) : SecretStore {
    override suspend fun read(): String? =
        withContext(Dispatchers.IO) {
            val stored = dataStore.data.first()
            val iv = stored[IV]
            val ciphertext = stored[CIPHERTEXT]
            if (iv == null || ciphertext == null) return@withContext null
            try {
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_BITS, iv))
                cipher.updateAAD(ASSOCIATED_DATA)
                cipher.doFinal(ciphertext).decodeToString()
            } catch (_: GeneralSecurityException) {
                // The Keystore key was replaced or the file came from elsewhere: the key is lost.
                null
            } catch (_: ProviderException) {
                null
            }
        }

    override suspend fun write(secret: String) {
        withContext(Dispatchers.IO) {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            // The provider picks a fresh random IV for every encryption.
            cipher.init(Cipher.ENCRYPT_MODE, secretKey())
            cipher.updateAAD(ASSOCIATED_DATA)
            val ciphertext = cipher.doFinal(secret.encodeToByteArray())
            val iv = cipher.iv
            dataStore.edit {
                it[IV] = iv
                it[CIPHERTEXT] = ciphertext
            }
        }
    }

    override suspend fun clear() {
        withContext(Dispatchers.IO) {
            dataStore.edit {
                it.remove(IV)
                it.remove(CIPHERTEXT)
            }
        }
    }

    companion object {
        /** The ciphertext's file, under `files/datastore/`. The backup rules name it. */
        const val FILE_NAME = "secrets.preferences_pb"

        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val TAG_BITS = 128
        private val IV = byteArrayPreferencesKey("api_key_iv")
        private val CIPHERTEXT = byteArrayPreferencesKey("api_key_ciphertext")

        // Binds the ciphertext to its purpose, so it can't be swapped for another of ours.
        private val ASSOCIATED_DATA = "live.undercroft.app/api-key".encodeToByteArray()

        /** The store for this app. Make one per process. */
        fun create(context: Context): KeystoreSecretStore {
            val file = context.filesDir.resolve("datastore/$FILE_NAME")
            val dataStore = PreferenceDataStoreFactory.createWithPath(produceFile = { file.toOkioPath() })
            return KeystoreSecretStore(dataStore, AndroidKeystoreKey::getOrCreate)
        }
    }
}

/** The AES key in the Android Keystore that encrypts the API key. */
internal object AndroidKeystoreKey {
    private const val PROVIDER = "AndroidKeyStore"
    private const val ALIAS = "live.undercroft.app.api-key"
    private const val KEY_BITS = 256

    @Synchronized
    fun getOrCreate(): SecretKey {
        val keyStore = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (keyStore.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val spec =
            KeyGenParameterSpec
                .Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_BITS)
                .setRandomizedEncryptionRequired(true)
                .build()
        return KeyGenerator
            .getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
            .apply { init(spec) }
            .generateKey()
    }
}
