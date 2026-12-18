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
import live.undercroft.core.client.ClientProvider
import live.undercroft.core.settings.PlatformServices
import live.undercroft.core.settings.SecretStore
import live.undercroft.core.settings.SettingsStore

/**
 * The app's one dependency graph, created once per process (by the Android `Application`
 * and the iOS entry point) and shared by every tab.
 */
@DependencyGraph(AppScope::class)
interface AppGraph : ViewModelGraph {
    val tabRouter: TabRouter
    val clientProvider: ClientProvider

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
