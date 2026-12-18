package live.undercroft.app.search

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import live.undercroft.app.ui.PlaceholderScreen

/** The Search tab's root: its own back stack, starting at [SearchHome]. */
@Composable
fun SearchTab(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(SearchNavKeys, SearchHome)
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        entryProvider =
            entryProvider {
                entry<SearchHome> {
                    PlaceholderScreen(
                        title = "Search",
                        message = "Postcode search arrives in a later build.",
                    )
                }
            },
    )
}
