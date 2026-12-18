package live.undercroft.app.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import live.undercroft.app.di.ProvideAppGraph
import live.undercroft.designsystem.UndercroftTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val graph = (application as UndercroftApplication).graph
        setContent {
            ProvideAppGraph(graph) {
                UndercroftTheme {
                    TabScaffold(tabRouter = graph.tabRouter)
                }
            }
        }
    }
}
