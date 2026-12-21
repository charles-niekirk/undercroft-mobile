package live.undercroft.app.di

import androidx.lifecycle.viewmodel.CreationExtras
import live.undercroft.app.address.AddressPickerViewModel
import live.undercroft.app.report.ReportViewModel
import live.undercroft.app.report.SaveReportViewModel
import live.undercroft.app.settings.FakeSettingsStore
import live.undercroft.app.settings.InMemorySecretStore
import live.undercroft.app.settings.SettingsViewModel
import live.undercroft.core.report.StreamingReportRepository
import live.undercroft.core.saved.ApiReportSaver
import live.undercroft.core.settings.BaseUrlPolicy
import live.undercroft.core.settings.PlatformServices
import live.undercroft.designsystem.attribution.KtorLogoLoader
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
    fun theReportRepositoryAndLogoLoaderAreOnePerGraph() {
        val graph = graph()
        assertIs<StreamingReportRepository>(graph.reportRepository)
        assertSame(graph.reportRepository, graph.reportRepository)
        assertIs<KtorLogoLoader>(graph.logoLoader)
        assertSame(graph.logoLoader, graph.logoLoader)
        graph.clientProvider.close()
    }

    @Test
    fun theReportViewModelFactoryComesFromTheGraph() {
        val graph = graph()
        val factory = graph.metroViewModelFactory.createManuallyAssistedFactory(ReportViewModel.Factory::class)()
        assertIs<ReportViewModel.Factory>(factory)
        graph.clientProvider.close()
    }

    @Test
    fun theAddressPickerViewModelFactoryComesFromTheGraph() {
        val graph = graph()
        val factory =
            graph.metroViewModelFactory.createManuallyAssistedFactory(AddressPickerViewModel.Factory::class)()
        assertIs<AddressPickerViewModel.Factory>(factory)
        assertSame(graph.addressRepository, graph.addressRepository)
        graph.clientProvider.close()
    }

    @Test
    fun theReportSaverIsOnePerGraphAndTheSaveViewModelFactoryComesFromIt() {
        val graph = graph()
        assertIs<ApiReportSaver>(graph.reportSaver)
        assertSame(graph.reportSaver, graph.reportSaver)
        val factory = graph.metroViewModelFactory.createManuallyAssistedFactory(SaveReportViewModel.Factory::class)()
        assertIs<SaveReportViewModel.Factory>(factory)
        graph.clientProvider.close()
    }

    @Test
    fun theSettingsViewModelComesFromTheGraph() {
        val graph = graph()
        assertIs<SettingsViewModel>(graph.metroViewModelFactory.create(SettingsViewModel::class, CreationExtras.Empty))
        graph.clientProvider.close()
    }
}
