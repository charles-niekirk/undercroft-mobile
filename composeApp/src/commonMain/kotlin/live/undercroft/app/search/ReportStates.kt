package live.undercroft.app.search

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.StateFlow
import live.undercroft.app.report.ReportUiState
import live.undercroft.app.saved.SavedReportKey

/**
 * The state of each open report in a tab's back stack, by the report's position in it, so a
 * screen above a report (card detail) can read what the report's ViewModel holds. The
 * ViewModel stays the owner: this holds only its read-only state flow, and it is dropped when
 * the report is popped, with the ViewModel.
 */
internal class ReportStates {
    private val byPosition = mutableMapOf<Int, StateFlow<ReportUiState>>()

    /** A report at [position] in the back stack is open, with this [state]. */
    fun register(
        position: Int,
        state: StateFlow<ReportUiState>,
    ) {
        byPosition[position] = state
    }

    /** The state of the nearest report below [position], or `null` if none is open. */
    fun below(
        backStack: List<NavKey>,
        position: Int,
    ): StateFlow<ReportUiState>? {
        val reportAt =
            (position - 1 downTo 0).firstOrNull {
                backStack[it].let { key -> key is ReportKey || key is SavedReportKey }
            }
                ?: return null
        return byPosition[reportAt]
    }

    /** The back stack now has [size] entries: forget reports that were popped. */
    fun trim(size: Int) {
        byPosition.keys.removeAll { it >= size }
    }
}

/** Pops the top entry, forgetting its report state if it was a report. */
internal fun NavBackStack<NavKey>.pop(reports: ReportStates) {
    removeLastOrNull()
    reports.trim(size)
}
