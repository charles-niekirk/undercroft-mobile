package live.undercroft.app.saved

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.datetime.TimeZone
import live.undercroft.app.report.ReportActions
import live.undercroft.app.report.ReportContent
import live.undercroft.app.report.ReportTitleBar
import live.undercroft.app.report.message
import live.undercroft.app.resources.Res
import live.undercroft.app.resources.action_open_settings
import live.undercroft.app.resources.action_retry
import live.undercroft.app.resources.action_try_another_id
import live.undercroft.app.resources.error_retry_in
import live.undercroft.app.resources.saved_failed_heading
import live.undercroft.app.resources.saved_notice
import live.undercroft.app.resources.saved_notice_older
import live.undercroft.app.resources.saved_opening
import live.undercroft.app.resources.saved_title_bar
import live.undercroft.core.error.UiError
import live.undercroft.designsystem.attribution.LogoLoader
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The saved report for [key]. Its ViewModel belongs to this nav entry: leaving the screen
 * clears it and cancels the request.
 */
@Composable
internal fun SavedReportScreen(
    key: SavedReportKey,
    onBack: () -> Unit,
    onOpenCard: (cardId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SavedReportViewModel =
        assistedMetroViewModel<SavedReportViewModel, SavedReportViewModel.Factory> { create(key) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SavedReportContent(
        state = state,
        logoLoader = viewModel.logoLoader,
        actions =
            ReportActions(
                onBack = onBack,
                onRetry = viewModel::retry,
                onOpenSettings = viewModel::openSettings,
                // Back to the id field, which still holds what was pasted.
                onChangePostcode = onBack,
                onOpenCard = onOpenCard,
            ),
        modifier = modifier.fillMaxSize(),
    )
}

/**
 * The saved report screen for [state], without its ViewModel (screenshot tests draw this).
 * Dates show in [timeZone].
 */
@Composable
internal fun SavedReportContent(
    state: SavedReportUiState,
    logoLoader: LogoLoader?,
    actions: ReportActions,
    modifier: Modifier = Modifier,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
) {
    when (state) {
        is SavedReportUiState.Loaded -> {
            // The live report's own screen, whole, under the saved report's dates.
            ReportContent(
                state = state.report,
                logoLoader = logoLoader,
                actions = actions,
                modifier = modifier,
                // A saved report can't be saved again, so no "Save and share".
                saveAndShare = null,
                header = { SavedNotice(state, timeZone) },
            )
        }

        SavedReportUiState.Opening -> {
            SavedMessage(actions, modifier) { Opening() }
        }

        is SavedReportUiState.Failed -> {
            SavedMessage(actions, modifier) { Failed(state, actions) }
        }
    }
}

@Composable
private fun SavedMessage(
    actions: ReportActions,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier = modifier) {
        Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
            ReportTitleBar(stringResource(Res.string.saved_title_bar), actions.onBack)
            Column(
                modifier =
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun SavedNotice(
    state: SavedReportUiState.Loaded,
    timeZone: TimeZone,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text =
                stringResource(
                    Res.string.saved_notice,
                    formatSavedDate(state.savedAt, timeZone),
                    formatSavedDate(state.expiresAt, timeZone),
                ),
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            text = stringResource(Res.string.saved_notice_older),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Opening() {
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(Res.string.saved_opening), style = MaterialTheme.typography.titleMedium)
        if (LocalInspectionMode.current) {
            // Previews and screenshots draw a still bar: an endless animation never settles.
            LinearProgressIndicator(progress = { STILL_PROGRESS }, modifier = Modifier.fillMaxWidth())
        } else {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ColumnScope.Failed(
    state: SavedReportUiState.Failed,
    actions: ReportActions,
) {
    val error = state.error
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(Res.string.saved_failed_heading), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(error.message), style = MaterialTheme.typography.bodyLarge)
        val seconds = state.retryInSeconds
        if (seconds != null) {
            Text(
                pluralStringResource(Res.plurals.error_retry_in, seconds.toInt(), seconds),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (error.action) {
            UiError.Action.OPEN_SETTINGS -> {
                Button(onClick = actions.onOpenSettings) { Text(stringResource(Res.string.action_open_settings)) }
                OutlinedButton(onClick = actions.onRetry) { Text(stringResource(Res.string.action_retry)) }
            }

            UiError.Action.RETRY -> {
                Button(onClick = actions.onRetry, enabled = state.canRetry) {
                    Text(stringResource(Res.string.action_retry))
                }
                TextButton(onClick = actions.onChangePostcode) {
                    Text(stringResource(Res.string.action_try_another_id))
                }
            }

            // Nothing to fix but the id: an id that expired or never existed stays that way.
            UiError.Action.EDIT_QUERY, UiError.Action.NONE -> {
                Button(onClick = actions.onChangePostcode) { Text(stringResource(Res.string.action_try_another_id)) }
            }
        }
    }
}

/** How far the still progress bar in previews and screenshots is drawn. */
private const val STILL_PROGRESS = 0.4f
