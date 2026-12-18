package live.undercroft.app.navigation

import kotlin.test.Test
import kotlin.test.assertEquals

class TabRouterTest {
    @Test
    fun startsOnSearch() {
        assertEquals(AppTab.SEARCH, TabRouter().selected.value)
    }

    @Test
    fun selectSwitchesTab() {
        val router = TabRouter()
        router.select(AppTab.SETTINGS)
        assertEquals(AppTab.SETTINGS, router.selected.value)
    }
}
