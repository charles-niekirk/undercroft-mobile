package live.undercroft.app.android

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import live.undercroft.app.R
import live.undercroft.app.navigation.AppTab
import live.undercroft.app.navigation.TabRouter
import live.undercroft.app.saved.SavedTab
import live.undercroft.app.saved.rememberSavedTabState
import live.undercroft.app.search.SearchTab
import live.undercroft.app.search.rememberSearchTabState
import live.undercroft.app.settings.SettingsTab

/**
 * The Android shell: a Material 3 [NavigationBar] over one Compose root per tab. Each
 * tab's state (its back stack included) is kept while another tab is showing.
 */
@Composable
internal fun TabScaffold(
    tabRouter: TabRouter,
    modifier: Modifier = Modifier,
) {
    val selected by tabRouter.selected.collectAsStateWithLifecycle()
    val tabStates = rememberSaveableStateHolder()
    // Above the tabs, so leaving Search or Saved doesn't pop their entries (and stop a request).
    val searchTab = rememberSearchTabState()
    val savedTab = rememberSavedTabState()
    Scaffold(
        modifier = modifier,
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == selected,
                        onClick = { tabRouter.select(tab) },
                        icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                        label = { Text(stringResource(tab.label)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        val tabModifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
        tabStates.SaveableStateProvider(selected.name) {
            when (selected) {
                AppTab.SEARCH -> SearchTab(tabModifier, searchTab)
                AppTab.SAVED -> SavedTab(tabModifier, savedTab)
                AppTab.SETTINGS -> SettingsTab(tabModifier)
            }
        }
    }
}

@get:StringRes
private val AppTab.label: Int
    get() =
        when (this) {
            AppTab.SEARCH -> R.string.tab_search
            AppTab.SAVED -> R.string.tab_saved
            AppTab.SETTINGS -> R.string.tab_settings
        }

@get:DrawableRes
private val AppTab.icon: Int
    get() =
        when (this) {
            AppTab.SEARCH -> R.drawable.ic_tab_search
            AppTab.SAVED -> R.drawable.ic_tab_saved
            AppTab.SETTINGS -> R.drawable.ic_tab_settings
        }
