package live.undercroft.app

import androidx.compose.ui.window.ComposeUIViewController
import live.undercroft.app.di.AppGraph
import live.undercroft.app.di.ProvideAppGraph
import live.undercroft.app.di.createAppGraph
import live.undercroft.app.navigation.TabRouter
import live.undercroft.app.saved.SavedTab
import live.undercroft.app.search.SearchTab
import live.undercroft.app.settings.SettingsTab
import live.undercroft.core.settings.iosPlatformServices
import live.undercroft.designsystem.UndercroftTheme
import platform.UIKit.UIViewController

/**
 * What the SwiftUI shell calls. Swift sees it as `IosEntryPoint.shared`. Every tab's view
 * controller shares the one [AppGraph], created on first use.
 */
object IosEntryPoint {
    private val graph: AppGraph by lazy { createAppGraph(iosPlatformServices()) }

    val tabRouter: TabRouter get() = graph.tabRouter

    fun searchTabViewController(): UIViewController =
        ComposeUIViewController {
            ProvideAppGraph(graph) { UndercroftTheme { SearchTab() } }
        }

    fun savedTabViewController(): UIViewController =
        ComposeUIViewController {
            ProvideAppGraph(graph) { UndercroftTheme { SavedTab() } }
        }

    fun settingsTabViewController(): UIViewController =
        ComposeUIViewController {
            ProvideAppGraph(graph) { UndercroftTheme { SettingsTab() } }
        }
}
