package live.undercroft.app.android

import android.app.Application
import live.undercroft.app.di.AppGraph
import live.undercroft.app.di.createAppGraph

class UndercroftApplication : Application() {
    /** The process's one graph, shared by every tab. */
    val graph: AppGraph by lazy { createAppGraph() }
}
