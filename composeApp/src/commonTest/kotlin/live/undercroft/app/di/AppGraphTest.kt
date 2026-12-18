package live.undercroft.app.di

import kotlin.test.Test
import kotlin.test.assertSame

class AppGraphTest {
    @Test
    fun tabRouterIsOnePerGraph() {
        val graph = createAppGraph()
        assertSame(graph.tabRouter, graph.tabRouter)
    }
}
