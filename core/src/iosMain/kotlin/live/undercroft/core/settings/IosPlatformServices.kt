package live.undercroft.core.settings

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask
import kotlin.experimental.ExperimentalNativeApi

/**
 * The iOS [PlatformServices]. Call it once per process, from the iOS entry point.
 *
 * A debug framework (the Xcode Debug configuration) may reach `localhost` over plain HTTP,
 * as the Debug build's App Transport Security exception allows, and reads the
 * `UndercroftDebugApiKey` that the Debug build copies into Info.plist from
 * `local.properties`. A release framework does neither.
 */
@OptIn(ExperimentalNativeApi::class, ExperimentalForeignApi::class)
fun iosPlatformServices(): PlatformServices {
    val debugBuild = Platform.isDebugBinary
    val supportDirectory =
        NSFileManager.defaultManager
            .URLForDirectory(NSApplicationSupportDirectory, NSUserDomainMask, null, true, null)
            ?.path
            ?: error("No Application Support directory")
    val debugApiKey =
        if (debugBuild) {
            (NSBundle.mainBundle.objectForInfoDictionaryKey(DEBUG_API_KEY) as? String)?.let(ApiKey::parse)
        } else {
            null
        }
    return PlatformServices(
        secretStore = KeychainSecretStore(),
        settingsStore =
            DataStoreSettingsStore
                .create("$supportDirectory/datastore/${DataStoreSettingsStore.FILE_NAME}"),
        baseUrlPolicy =
            BaseUrlPolicy(
                cleartextHosts = if (debugBuild) BaseUrlPolicy.IOS_DEBUG_CLEARTEXT_HOSTS else emptySet(),
            ),
        debugApiKey = debugApiKey,
    )
}

private const val DEBUG_API_KEY = "UndercroftDebugApiKey"
