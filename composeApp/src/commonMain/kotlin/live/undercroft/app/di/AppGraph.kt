package live.undercroft.app.di

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.createGraphFactory
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import live.undercroft.app.navigation.TabRouter
import live.undercroft.core.address.AddressRepository
import live.undercroft.core.address.DefaultAddressRepository
import live.undercroft.core.client.ClientAddressSource
import live.undercroft.core.client.ClientProvider
import live.undercroft.core.client.ClientReportEventSource
import live.undercroft.core.report.ClientSavedReportRepository
import live.undercroft.core.report.ReportRepository
import live.undercroft.core.report.SavedReportRepository
import live.undercroft.core.report.StreamingReportRepository
import live.undercroft.core.saved.ApiReportSaver
import live.undercroft.core.saved.ReportSaver
import live.undercroft.core.settings.PlatformServices
import live.undercroft.core.settings.SecretStore
import live.undercroft.core.settings.SettingsStore
import live.undercroft.designsystem.attribution.KtorLogoLoader
import live.undercroft.designsystem.attribution.LogoLoader
import kotlin.time.Clock

/**
 * The app's one dependency graph, created once per process (by the Android `Application`
 * and the iOS entry point) and shared by every tab.
 */
@DependencyGraph(AppScope::class)
interface AppGraph : ViewModelGraph {
    val tabRouter: TabRouter
    val clientProvider: ClientProvider
    val reportRepository: ReportRepository
    val addressRepository: AddressRepository
    val reportSaver: ReportSaver
    val savedReportRepository: SavedReportRepository
    val logoLoader: LogoLoader

    @Provides
    fun secretStore(platform: PlatformServices): SecretStore = platform.secretStore

    @Provides
    fun settingsStore(platform: PlatformServices): SettingsStore = platform.settingsStore

    /** Work that outlives any screen, such as loading the key and watching the settings. */
    @Provides
    @SingleIn(AppScope::class)
    fun appScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @SingleIn(AppScope::class)
    fun clientProvider(
        secrets: SecretStore,
        settings: SettingsStore,
        scope: CoroutineScope,
    ): ClientProvider = ClientProvider(secrets, settings, scope)

    /** The one clock: report countdowns tick against the same clock that dates them. */
    @Provides
    @SingleIn(AppScope::class)
    fun clock(): Clock = Clock.System

    /** Reports stream through the SDK's `streamReport`, on the provider's current client. */
    @Provides
    @SingleIn(AppScope::class)
    fun reportRepository(
        clients: ClientProvider,
        clock: Clock,
    ): ReportRepository = StreamingReportRepository(ClientReportEventSource(clients), clock)

    /** The address picker's lookup, on the provider's current client. */
    @Provides
    @SingleIn(AppScope::class)
    fun addressRepository(
        clients: ClientProvider,
        clock: Clock,
    ): AddressRepository = DefaultAddressRepository(ClientAddressSource(clients), clock)

    /** Saves a report (`POST /v1/reports`) on the provider's current client. */
    @Provides
    @SingleIn(AppScope::class)
    fun reportSaver(
        clients: ClientProvider,
        clock: Clock,
    ): ReportSaver = ApiReportSaver(clients, clock)

    /** Saved reports open through the SDK's `reports.fetch`, on the provider's current client. */
    @Provides
    @SingleIn(AppScope::class)
    fun savedReportRepository(
        clients: ClientProvider,
        clock: Clock,
    ): SavedReportRepository = ClientSavedReportRepository(clients, clock)

    /**
     * Fetches the Ofcom logo, with its own plain HTTP client: never the SDK's, which sends the
     * API key. One per process, so the logo is fetched once.
     */
    @Provides
    @SingleIn(AppScope::class)
    fun logoLoader(): LogoLoader = KtorLogoLoader()

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides platform: PlatformServices,
        ): AppGraph
    }
}

/** Creates the graph. Lives here so the app shells don't need the Metro compiler plugin. */
fun createAppGraph(platform: PlatformServices): AppGraph = createGraphFactory<AppGraph.Factory>().create(platform)

/** Makes [graph]'s ViewModels available to every screen inside [content]. */
@Composable
fun ProvideAppGraph(
    graph: AppGraph,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalMetroViewModelFactory provides graph.metroViewModelFactory, content = content)
}
