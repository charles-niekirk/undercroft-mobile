package live.undercroft.core.settings

/**
 * What only the platform shell can make, handed to the app graph once per process:
 * `androidPlatformServices(context, …)` on Android, `iosPlatformServices()` on iOS.
 *
 * @param debugApiKey A key to prefill Settings with. Only debug builds pass one (from
 *   `local.properties`); release builds always pass `null`.
 */
class PlatformServices(
    val secretStore: SecretStore,
    val settingsStore: SettingsStore,
    val baseUrlPolicy: BaseUrlPolicy,
    val debugApiKey: ApiKey? = null,
)
