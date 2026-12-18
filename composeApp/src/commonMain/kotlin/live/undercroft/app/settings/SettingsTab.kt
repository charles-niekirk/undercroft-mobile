package live.undercroft.app.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import live.undercroft.app.ui.PlaceholderScreen

/** The Settings tab's root: its own back stack, starting at [SettingsHome]. */
@Composable
fun SettingsTab(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(SettingsNavKeys, SettingsHome)
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        entryProvider =
            entryProvider {
                entry<SettingsHome> {
                    PlaceholderScreen(
                        title = "Settings",
                        message = "Your API key and server settings arrive in a later build.",
                    )
                }
            },
    )
}
