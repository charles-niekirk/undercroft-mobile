package live.undercroft.app.android

import android.app.Application
import live.undercroft.app.BuildConfig
import live.undercroft.app.di.AppGraph
import live.undercroft.app.di.createAppGraph
import live.undercroft.core.settings.androidPlatformServices

class UndercroftApplication : Application() {
    /** The process's one graph, shared by every tab. */
    val graph: AppGraph by lazy {
        createAppGraph(androidPlatformServices(this, debugBuild = BuildConfig.DEBUG, debugApiKey = DEBUG_API_KEY))
    }
}
