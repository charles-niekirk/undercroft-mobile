package live.undercroft.app.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.createGraph
import live.undercroft.app.navigation.TabRouter

/**
 * The app's one dependency graph, created once per process (by the Android `Application`
 * and the iOS entry point) and shared by every tab.
 */
@DependencyGraph(AppScope::class)
interface AppGraph {
    val tabRouter: TabRouter
}

/** Creates the graph. Lives here so the app shells don't need the Metro compiler plugin. */
fun createAppGraph(): AppGraph = createGraph<AppGraph>()
