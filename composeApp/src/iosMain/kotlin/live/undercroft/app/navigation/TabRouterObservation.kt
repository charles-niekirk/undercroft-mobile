package live.undercroft.app.navigation

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** The tab selected now. Swift reads this for its initial selection. */
val TabRouter.current: AppTab get() = selected.value

/**
 * Calls [onChange] on the main thread each time the selected tab changes, until the
 * returned subscription is cancelled. Swift can't collect a `StateFlow`, so the shell
 * uses this.
 */
fun TabRouter.observe(onChange: (AppTab) -> Unit): TabRouterSubscription {
    val scope = MainScope()
    scope.launch { selected.drop(1).collect { onChange(it) } }
    return TabRouterSubscription(scope)
}

class TabRouterSubscription internal constructor(
    private val scope: CoroutineScope,
) {
    fun cancel() {
        scope.cancel()
    }
}
