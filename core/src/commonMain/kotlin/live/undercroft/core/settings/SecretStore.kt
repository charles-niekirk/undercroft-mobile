package live.undercroft.core.settings

/**
 * Where the API key is kept: the Android Keystore or the iOS Keychain, and nowhere else.
 * It holds only the key. Implementations never log what they store.
 *
 * - Android: `KeystoreSecretStore`, an AES-256-GCM key in the Android Keystore encrypting
 *   the API key, with the ciphertext in its own DataStore file (excluded from backup).
 * - iOS: `KeychainSecretStore`, a generic password readable only while the device is
 *   unlocked, and never migrated to another device.
 */
interface SecretStore {
    /** The stored key, or `null` if there is none or it can no longer be read. */
    suspend fun read(): String?

    /** Replaces the stored key with [secret]. */
    suspend fun write(secret: String)

    /** Removes the stored key, if there is one. */
    suspend fun clear()
}
