package live.undercroft.app.search

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import live.undercroft.app.report.ReportScreen

/**
 * The Search tab's back stack and its entries, decorated so each entry has its own saved state
 * and ViewModels, cleared when it is popped: popping a report cancels its stream.
 *
 * Remember it where it outlives the tab's own content. A shell that takes a hidden tab out of
 * the composition (Android's) remembers it above the tabs; otherwise leaving the tab would
 * count as popping every entry, and a report would stop and start again.
 */
@Stable
class SearchTabState internal constructor(
    internal val backStack: NavBackStack<NavKey>,
    internal val entries: List<NavEntry<NavKey>>,
)

@Composable
fun rememberSearchTabState(): SearchTabState {
    val backStack = rememberNavBackStack(SearchNavKeys, SearchHome)
    val entries =
        rememberDecoratedNavEntries(
            backStack = backStack,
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
    return SearchTabState(backStack, entries)
}

/** The Search tab's root: its own back stack, starting at [SearchHome]. */
@Composable
fun SearchTab(
    modifier: Modifier = Modifier,
    state: SearchTabState = rememberSearchTabState(),
) {
    NavDisplay(
        entries = state.entries,
        modifier = modifier,
        onBack = { state.backStack.removeLastOrNull() },
    )
}
