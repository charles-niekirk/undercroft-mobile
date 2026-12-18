package live.undercroft.app.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay

/** The Settings tab's root: its own back stack, starting at [SettingsHome]. */
@Composable
fun SettingsTab(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(SettingsNavKeys, SettingsHome)
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        // Each entry gets its own ViewModels, cleared when it leaves the back stack.
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        entryProvider =
            entryProvider {
                entry<SettingsHome> { SettingsScreen() }
            },
    )
}
