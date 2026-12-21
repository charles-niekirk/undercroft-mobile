package live.undercroft.app.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import live.undercroft.app.resources.Res
import live.undercroft.app.resources.action_open_settings
import live.undercroft.app.resources.action_retry
import live.undercroft.app.resources.error_retry_in
import live.undercroft.app.resources.save_action
import live.undercroft.app.resources.save_failed_heading
import live.undercroft.app.resources.save_heading
import live.undercroft.app.resources.save_intro
import live.undercroft.app.resources.save_retry_in_days
import live.undercroft.app.resources.save_retry_in_hours
import live.undercroft.app.resources.save_retry_in_minutes
import live.undercroft.app.resources.save_saved_expires
import live.undercroft.app.resources.save_saved_id
import live.undercroft.app.resources.save_saved_secret
import live.undercroft.app.resources.save_saving
import live.undercroft.app.resources.save_share_again
import live.undercroft.app.search.ReportKey
import live.undercroft.app.share.TextSharer
import live.undercroft.app.share.rememberTextSharer
import live.undercroft.core.error.UiError
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What the "Save and share" section can ask for. */
internal class SaveActions(
    val onSaveAndShare: () -> Unit,
    val onOpenSettings: () -> Unit,
)

/**
 * "Save and share" for a complete report, with its ViewModel: opens the share sheet each time
 * the ViewModel says a share is pending.
 */
@Composable
internal fun SaveAndShare(
    key: ReportKey,
    modifier: Modifier = Modifier,
    viewModel: SaveReportViewModel =
        assistedMetroViewModel<SaveReportViewModel, SaveReportViewModel.Factory> { create(key) },
    sharer: TextSharer = rememberTextSharer(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pending = (state as? SaveUiState.Saved)?.takeIf { it.sharePending }
    LaunchedEffect(pending) {
        if (pending != null) {
            sharer.share(shareText(pending.report))
            viewModel.shareOpened()
        }
    }
    SaveShareSection(
        state = state,
        actions = SaveActions(viewModel::saveAndShare, viewModel::openSettings),
        modifier = modifier,
    )
}

/**
 * The "Save and share" section for [state], without its ViewModel (screenshot tests draw
 * this). Expiry dates are shown in [zone].
 */
@Composable
internal fun SaveShareSection(
    state: SaveUiState,
    actions: SaveActions,
    modifier: Modifier = Modifier,
    zone: TimeZone = TimeZone.currentSystemDefault(),
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(Res.string.save_heading),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        when (state) {
            SaveUiState.Idle -> Idle(actions)
            SaveUiState.Saving -> Saving()
            is SaveUiState.Saved -> Saved(state, actions, zone)
            is SaveUiState.Failed -> Failed(state, actions)
        }
    }
}

@Composable
private fun ColumnScope.Idle(actions: SaveActions) {
    Text(stringResource(Res.string.save_intro), style = MaterialTheme.typography.bodyMedium)
    Button(onClick = actions.onSaveAndShare) { Text(stringResource(Res.string.save_action)) }
}

@Composable
private fun Saving() {
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(Res.string.save_saving), style = MaterialTheme.typography.bodyMedium)
        if (LocalInspectionMode.current) {
            // Previews and screenshots draw a still bar: an endless animation never settles.
            LinearProgressIndicator(progress = { STILL_PROGRESS }, modifier = Modifier.fillMaxWidth())
        } else {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ColumnScope.Saved(
    state: SaveUiState.Saved,
    actions: SaveActions,
    zone: TimeZone,
) {
    val report = state.report
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            stringResource(Res.string.save_saved_expires, formatDate(report.expiresAt, zone)),
            style = MaterialTheme.typography.bodyLarge,
        )
        SelectionContainer {
            Text(stringResource(Res.string.save_saved_id, report.id), style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            stringResource(Res.string.save_saved_secret),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    OutlinedButton(onClick = actions.onSaveAndShare) { Text(stringResource(Res.string.save_share_again)) }
}

@Composable
private fun ColumnScope.Failed(
    state: SaveUiState.Failed,
    actions: SaveActions,
) {
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(stringResource(Res.string.save_failed_heading), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(state.error.saveMessage), style = MaterialTheme.typography.bodyLarge)
        val seconds = state.retryInSeconds
        if (seconds != null) Text(retryInText(seconds), style = MaterialTheme.typography.bodyMedium)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.error.action == UiError.Action.OPEN_SETTINGS) {
            Button(onClick = actions.onOpenSettings) { Text(stringResource(Res.string.action_open_settings)) }
        }
        if (state.retryOffered) {
            val retry: @Composable () -> Unit = { Text(stringResource(Res.string.action_retry)) }
            if (state.error.action == UiError.Action.OPEN_SETTINGS) {
                OutlinedButton(onClick = actions.onSaveAndShare, enabled = state.canRetry, content = { retry() })
            } else {
                Button(onClick = actions.onSaveAndShare, enabled = state.canRetry, content = { retry() })
            }
        }
    }
}

/**
 * How long until Retry, for a countdown of [seconds]: seconds up to two minutes, then minutes,
 * hours and days, rounded up. A save's `Retry-After` can be days (`saved-report-limit`).
 */
@Composable
private fun retryInText(seconds: Long): String {
    val minutes = (seconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE
    val hours = (minutes + MINUTES_PER_HOUR - 1) / MINUTES_PER_HOUR
    val days = (hours + HOURS_PER_DAY - 1) / HOURS_PER_DAY
    return when {
        seconds <= SHOW_SECONDS_UP_TO -> {
            pluralStringResource(Res.plurals.error_retry_in, seconds.toInt(), seconds)
        }

        minutes <= SHOW_MINUTES_UP_TO -> {
            pluralStringResource(
                Res.plurals.save_retry_in_minutes,
                minutes.toInt(),
                minutes,
            )
        }

        hours <= SHOW_HOURS_UP_TO -> {
            pluralStringResource(Res.plurals.save_retry_in_hours, hours.toInt(), hours)
        }

        else -> {
            pluralStringResource(Res.plurals.save_retry_in_days, days.toInt(), days)
        }
    }
}

private const val SECONDS_PER_MINUTE = 60L
private const val MINUTES_PER_HOUR = 60L
private const val HOURS_PER_DAY = 24L
private const val SHOW_SECONDS_UP_TO = 120L
private const val SHOW_MINUTES_UP_TO = 120L
private const val SHOW_HOURS_UP_TO = 48L

/** How far the still progress bar in previews and screenshots is drawn. */
private const val STILL_PROGRESS = 0.4f
