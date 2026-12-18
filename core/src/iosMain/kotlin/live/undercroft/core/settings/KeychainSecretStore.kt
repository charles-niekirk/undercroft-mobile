package live.undercroft.core.settings

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.SecItemUpdate
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleWhenUnlockedThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.darwin.OSStatus

/**
 * The iOS [SecretStore]: one generic-password item in the Keychain, readable only while
 * the device is unlocked, and never synced or migrated to another device
 * (`kSecAttrAccessibleWhenUnlockedThisDeviceOnly`).
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class KeychainSecretStore(
    private val service: String = DEFAULT_SERVICE,
    private val account: String = DEFAULT_ACCOUNT,
) : SecretStore {
    override suspend fun read(): String? =
        withContext(Dispatchers.IO) {
            keychainQuery(kSecReturnData to kCFBooleanTrue, kSecMatchLimit to kSecMatchLimitOne) { query ->
                memScoped {
                    val result = alloc<CFTypeRefVar>()
                    when (val status = SecItemCopyMatching(query, result.ptr)) {
                        errSecSuccess -> {
                            val data = CFBridgingRelease(result.value) as NSData
                            NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString()
                        }

                        errSecItemNotFound -> {
                            null
                        }

                        else -> {
                            throw KeychainException("read", status)
                        }
                    }
                }
            }
        }

    override suspend fun write(secret: String) {
        withContext(Dispatchers.IO) {
            val data =
                NSString.create(string = secret).dataUsingEncoding(NSUTF8StringEncoding)
                    ?: throw KeychainException("encode", 0)
            val dataRef = CFBridgingRetain(data)
            try {
                val updated =
                    keychainQuery { query ->
                        cfDictionary(
                            kSecValueData to dataRef,
                            kSecAttrAccessible to kSecAttrAccessibleWhenUnlockedThisDeviceOnly,
                        ) { attributes -> SecItemUpdate(query, attributes) }
                    }
                when (updated) {
                    errSecSuccess -> {
                        Unit
                    }

                    errSecItemNotFound -> {
                        val added =
                            keychainQuery(
                                kSecValueData to dataRef,
                                kSecAttrAccessible to kSecAttrAccessibleWhenUnlockedThisDeviceOnly,
                            ) { attributes -> SecItemAdd(attributes, null) }
                        if (added != errSecSuccess) throw KeychainException("add", added)
                    }

                    else -> {
                        throw KeychainException("update", updated)
                    }
                }
            } finally {
                CFRelease(dataRef)
            }
        }
    }

    override suspend fun clear() {
        withContext(Dispatchers.IO) {
            val status = keychainQuery { query -> SecItemDelete(query) }
            if (status != errSecSuccess && status != errSecItemNotFound) throw KeychainException("delete", status)
        }
    }

    /** A query for this store's one item, plus [extra] entries. */
    private fun <T> keychainQuery(
        vararg extra: Pair<CFStringRef?, CFTypeRef?>,
        block: (CFDictionaryRef?) -> T,
    ): T {
        val serviceRef = CFBridgingRetain(service)
        val accountRef = CFBridgingRetain(account)
        try {
            return cfDictionary(
                kSecClass to kSecClassGenericPassword,
                kSecAttrService to serviceRef,
                kSecAttrAccount to accountRef,
                *extra,
                block = block,
            )
        } finally {
            CFRelease(serviceRef)
            CFRelease(accountRef)
        }
    }

    private fun <T> cfDictionary(
        vararg entries: Pair<CFStringRef?, CFTypeRef?>,
        block: (CFDictionaryRef?) -> T,
    ): T {
        val dictionary =
            CFDictionaryCreateMutable(
                null,
                entries.size.convert(),
                kCFTypeDictionaryKeyCallBacks.ptr,
                kCFTypeDictionaryValueCallBacks.ptr,
            )
        try {
            for ((key, value) in entries) CFDictionaryAddValue(dictionary, key, value)
            return block(dictionary)
        } finally {
            CFRelease(dictionary)
        }
    }

    companion object {
        const val DEFAULT_SERVICE = "live.undercroft.app"
        const val DEFAULT_ACCOUNT = "api-key"
    }
}

/** A Keychain call failed with [status] (an `OSStatus`, e.g. `-34018` for a missing entitlement). */
class KeychainException(
    operation: String,
    val status: OSStatus,
) : RuntimeException("Keychain $operation failed: OSStatus $status")
