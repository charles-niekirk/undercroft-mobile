package live.undercroft.core.settings

import android.content.Context

/**
 * The Android [PlatformServices]. Call it once per process, from the `Application`.
 *
 * @param debugBuild The app's `BuildConfig.DEBUG`. Only a debug build may reach a local
 *   server over plain HTTP, or take [debugApiKey].
 * @param debugApiKey The key from `local.properties`, in debug builds only. Ignored unless
 *   [debugBuild], and if it isn't a well-formed key.
 */
fun androidPlatformServices(
    context: Context,
    debugBuild: Boolean,
    debugApiKey: String?,
): PlatformServices {
    val app = context.applicationContext
    val settingsFile = app.filesDir.resolve("datastore/${DataStoreSettingsStore.FILE_NAME}")
    return PlatformServices(
        secretStore = KeystoreSecretStore.create(app),
        settingsStore = DataStoreSettingsStore.create(settingsFile.absolutePath),
        baseUrlPolicy =
            BaseUrlPolicy(
                cleartextHosts = if (debugBuild) BaseUrlPolicy.ANDROID_DEBUG_CLEARTEXT_HOSTS else emptySet(),
            ),
        debugApiKey = if (debugBuild) debugApiKey?.let(ApiKey::parse) else null,
    )
}
