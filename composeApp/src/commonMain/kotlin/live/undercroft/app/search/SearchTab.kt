package live.undercroft.app.search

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
import live.undercroft.app.address.AddressPickerScreen
import live.undercroft.app.card.CardDetailScreen
import live.undercroft.app.report.ReportScreen
import live.undercroft.app.report.ReportViewModel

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
    internal val reports: ReportStates,
)

@Composable
fun rememberSearchTabState(): SearchTabState {
    val backStack = rememberNavBackStack(SearchNavKeys, SearchHome)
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
                    entry<SearchHome> {
                        SearchScreen(
                            onGetReport = { postcode -> backStack.add(AddressPickerKey(postcode)) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    entry<AddressPickerKey> { key ->
                        AddressPickerScreen(
                            key = key,
                            onBack = { backStack.removeLastOrNull() },
                            // A UPRN for that building's report, or none for the postcode's centre.
                            onChoose = { uprn -> backStack.add(ReportKey(key.postcode, uprn)) },
                            onChangePostcode = { backStack.removeLastOrNull() },
                        )
                    }
                    entry<ReportKey> { key ->
                        val viewModel =
                            assistedMetroViewModel<ReportViewModel, ReportViewModel.Factory> { create(key) }
                        // Card detail, pushed above this report, reads the report's state from here.
                        SideEffect { reports.register(backStack.lastIndexOf(key), viewModel.state) }
                        ReportScreen(
                            key = key,
                            onBack = { backStack.pop(reports) },
                            // Back to the postcode field, which still holds what was typed.
                            onChangePostcode = { backStack.retainFirst(reports) },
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
    return SearchTabState(backStack, entries, reports)
}

/** Pops everything above the first entry, the postcode field. */
private fun NavBackStack<NavKey>.retainFirst(reports: ReportStates) {
    while (size > 1) removeLastOrNull()
    reports.trim(size)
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
        onBack = { state.backStack.pop(state.reports) },
    )
}
