package live.undercroft.app.report

import live.undercroft.core.error.UiError
import live.undercroft.core.saved.SavedReportRef

/**
 * Where "Save and share" is, for one complete report.
 *
 * Held in memory only. The saved id is a key to the report, so it is never put in a nav
 * key, `rememberSaveable` or `SavedStateHandle` (rule 8 and 9); history is 4.3's.
 */
sealed interface SaveUiState {
    /** Nothing saved yet. */
    data object Idle : SaveUiState

    /** `POST /v1/reports` is in flight. */
    data object Saving : SaveUiState

    /**
     * The report is saved.
     *
     * @property sharePending The share sheet should open now, once. The screen opens it and
     *   tells the ViewModel, so a recomposition never opens it twice.
     */
    data class Saved(
        val report: SavedReportRef,
        val sharePending: Boolean,
    ) : SaveUiState

    /**
     * Nothing was saved.
     *
     * @property retryInSeconds Whole seconds left of a `Retry-After` countdown (`report-expiring`,
     *   `saved-report-limit`, `rate-limited`), or `null` when there is none or it has ended.
     */
    data class Failed(
        val error: UiError,
        val retryInSeconds: Long? = null,
    ) : SaveUiState {
        /** Retry is offered for these errors, and enabled once any countdown ends. */
        val retryOffered: Boolean
            get() = error.action == UiError.Action.RETRY || error.action == UiError.Action.OPEN_SETTINGS

        val canRetry: Boolean get() = retryOffered && retryInSeconds == null
    }
}
