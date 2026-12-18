package live.undercroft.app.navigation

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The selected top-level tab, shared by the whole app. The Android scaffold and the
 * SwiftUI shell both observe [selected] and report the user's taps through [select], so
 * code anywhere (a 401 sending the user to Settings, say) can switch tabs.
 */
@Inject
@SingleIn(AppScope::class)
class TabRouter {
    private val _selected = MutableStateFlow(AppTab.SEARCH)
    val selected: StateFlow<AppTab> = _selected.asStateFlow()

    fun select(tab: AppTab) {
        _selected.value = tab
    }
}
