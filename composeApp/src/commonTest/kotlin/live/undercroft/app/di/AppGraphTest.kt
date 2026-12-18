package live.undercroft.app.di

import androidx.lifecycle.viewmodel.CreationExtras
import live.undercroft.app.settings.FakeSettingsStore
import live.undercroft.app.settings.InMemorySecretStore
import live.undercroft.app.settings.SettingsViewModel
import live.undercroft.core.settings.BaseUrlPolicy
import live.undercroft.core.settings.PlatformServices
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertSame

class AppGraphTest {
    private fun graph() = createAppGraph(PlatformServices(InMemorySecretStore(), FakeSettingsStore(), BaseUrlPolicy()))

    @Test
    fun tabRouterIsOnePerGraph() {
        val graph = graph()
        assertSame(graph.tabRouter, graph.tabRouter)
    }

    @Test
    fun clientProviderIsOnePerGraph() {
        val graph = graph()
        assertSame(graph.clientProvider, graph.clientProvider)
        graph.clientProvider.close()
    }

    @Test
    fun theSettingsViewModelComesFromTheGraph() {
        val graph = graph()
        assertIs<SettingsViewModel>(graph.metroViewModelFactory.create(SettingsViewModel::class, CreationExtras.Empty))
        graph.clientProvider.close()
    }
}
