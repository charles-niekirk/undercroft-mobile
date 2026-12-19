package live.undercroft.app.search

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import live.undercroft.app.report.ReportScreen

/** The Search tab's root: its own back stack, starting at [SearchHome]. */
@Composable
fun SearchTab(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(SearchNavKeys, SearchHome)
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        // Each entry gets its own ViewModels, cleared when it leaves the back stack: popping a
        // report cancels its stream.
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        entryProvider =
            entryProvider {
                entry<SearchHome> {
                    SearchScreen(
                        onGetReport = { postcode -> backStack.add(ReportKey(postcode)) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                entry<ReportKey> { key ->
                    ReportScreen(key = key, onBack = { backStack.removeLastOrNull() })
                }
            },
    )
}
