package live.undercroft.app.saved

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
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
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import live.undercroft.app.card.CardDetailScreen
import live.undercroft.app.search.CardKey
import live.undercroft.app.search.ReportStates
import live.undercroft.app.search.pop

/**
 * The Saved tab's back stack and its entries, decorated so each entry has its own saved state
 * and ViewModels, cleared when it is popped: popping a saved report cancels its request.
 *
 * Remember it where it outlives the tab's own content, as the Search tab's is: a shell that
 * takes a hidden tab out of the composition (Android's) remembers it above the tabs.
 */
@Stable
class SavedTabState internal constructor(
    internal val backStack: NavBackStack<NavKey>,
    internal val entries: List<NavEntry<NavKey>>,
    internal val reports: ReportStates,
)

@Composable
fun rememberSavedTabState(): SavedTabState {
    val backStack = rememberNavBackStack(SavedNavKeys, SavedHome)
    val reports = remember { ReportStates() }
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
                    entry<SavedHome> {
                        SavedScreen(
                            onOpen = { id -> backStack.add(SavedReportKey(id)) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    entry<SavedReportKey> { key ->
                        val viewModel =
                            assistedMetroViewModel<SavedReportViewModel, SavedReportViewModel.Factory> { create(key) }
                        // Card detail, pushed above this report, reads the report's state from here.
                        SideEffect { reports.register(backStack.lastIndexOf(key), viewModel.report) }
                        SavedReportScreen(
                            key = key,
                            onBack = { backStack.pop(reports) },
                            onOpenCard = { cardId -> backStack.add(CardKey(cardId)) },
                            viewModel = viewModel,
                        )
                    }
                    entry<CardKey> { key ->
                        CardDetailScreen(
                            cardId = key.cardId,
                            report = reports.below(backStack, backStack.lastIndexOf(key)),
                            onBack = { backStack.pop(reports) },
                        )
                    }
                },
        )
    return SavedTabState(backStack, entries, reports)
}

/** The Saved tab's root: its own back stack, starting at [SavedHome]. */
@Composable
fun SavedTab(
    modifier: Modifier = Modifier,
    state: SavedTabState = rememberSavedTabState(),
) {
    NavDisplay(
        entries = state.entries,
        modifier = modifier,
        onBack = { state.backStack.pop(state.reports) },
    )
}
