package live.undercroft.app.navigation

import kotlin.test.Test
import kotlin.test.assertEquals

class TabRouterTest {
    @Test
    fun startsOnSearch() {
        assertEquals(AppTab.SEARCH, TabRouter().selected.value)
    }

    @Test
    fun tabsAreSearchSavedSettingsInThatOrder() {
        assertEquals(listOf(AppTab.SEARCH, AppTab.SAVED, AppTab.SETTINGS), AppTab.entries)
    }

    @Test
    fun selectSwitchesToSaved() {
        val router = TabRouter()
        router.select(AppTab.SAVED)
        assertEquals(AppTab.SAVED, router.selected.value)
    }

    @Test
    fun selectSwitchesTab() {
        val router = TabRouter()
        router.select(AppTab.SETTINGS)
        assertEquals(AppTab.SETTINGS, router.selected.value)
    }
}
