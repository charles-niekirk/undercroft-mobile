package live.undercroft.app.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import live.undercroft.app.map.LatLng
import live.undercroft.app.map.ReportMap
import live.undercroft.app.resources.Res
import live.undercroft.app.resources.action_change_postcode
import live.undercroft.app.resources.action_open_settings
import live.undercroft.app.resources.action_retry
import live.undercroft.app.resources.error_retry_in
import live.undercroft.app.resources.nav_back
import live.undercroft.app.resources.report_cards_heading
import live.undercroft.app.resources.report_counts_heading
import live.undercroft.app.resources.report_failed_cards_discarded
import live.undercroft.app.resources.report_failed_heading
import live.undercroft.app.resources.report_in_progress
import live.undercroft.app.resources.report_in_progress_body
import live.undercroft.app.resources.report_map_heading
import live.undercroft.app.resources.report_sources_pending
import live.undercroft.app.resources.report_starting
import live.undercroft.app.resources.report_title
import live.undercroft.app.resources.report_title_uprn
import live.undercroft.app.search.ReportKey
import live.undercroft.app.ui.AppIcons
import live.undercroft.core.error.UiError
import live.undercroft.designsystem.attribution.AttributionBlock
import live.undercroft.designsystem.attribution.LogoLoader
import live.undercroft.designsystem.card.CatchCardSummary
import live.undercroft.designsystem.report.JurisdictionBanner
import live.undercroft.designsystem.report.PrecisionStatement
import live.undercroft.designsystem.report.SummaryCounts
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import undercroft.client.model.CatchCard
import undercroft.client.model.Precision

/**
 * The report for [key]. Its ViewModel belongs to this nav entry: leaving the screen clears it
 * and cancels the stream.
 */
@Composable
internal fun ReportScreen(
    key: ReportKey,
    onBack: () -> Unit,
    onOpenCard: (cardId: String) -> Unit,
    modifier: Modifier = Modifier,
    onChangePostcode: () -> Unit = onBack,
    viewModel: ReportViewModel = assistedMetroViewModel<ReportViewModel, ReportViewModel.Factory> { create(key) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReportContent(
        state = state,
        logoLoader = viewModel.logoLoader,
        actions =
            ReportActions(
                onBack = onBack,
                onRetry = viewModel::retry,
                onOpenSettings = viewModel::openSettings,
                onChangePostcode = onChangePostcode,
                onOpenCard = onOpenCard,
            ),
        modifier = modifier.fillMaxSize(),
        saveAndShare = { SaveAndShare(key) },
    )
}

/** What the report screen can ask for. */
internal class ReportActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onChangePostcode: () -> Unit,
    val onOpenCard: (cardId: String) -> Unit,
)

/**
 * The report screen for [state], without its ViewModel (screenshot tests draw this). It is as
 * tall as its content unless [modifier] says otherwise, and scrolls.
 *
 * @param saveAndShare The "Save and share" section, shown on a complete report. `null` for a
 *   report that is already saved.
 * @param header Shown above the report, in its scrolling column: the saved report's dates, say.
 */
@Composable
internal fun ReportContent(
    state: ReportUiState,
    logoLoader: LogoLoader?,
    actions: ReportActions,
    modifier: Modifier = Modifier,
    saveAndShare: (@Composable () -> Unit)? = null,
    header: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Surface(modifier = modifier) {
        Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
            ReportTitleBar(reportTitle(state), actions.onBack)
            Column(
                modifier =
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                header?.invoke(this)
                when (val content = state.content) {
                    is ReportContent.InProgress -> InProgress(state, content, actions.onOpenCard)
                    is ReportContent.Complete -> Complete(content, logoLoader, actions.onOpenCard, saveAndShare)
                    is ReportContent.Failed -> Failed(content, actions)
                }
            }
        }
    }
}

@Composable
private fun reportTitle(state: ReportUiState): String =
    if (state.uprn == null) {
        stringResource(Res.string.report_title, state.postcode)
    } else {
        stringResource(Res.string.report_title_uprn, state.postcode, state.uprn)
    }

/** The back arrow and [title] that head a report screen. */
@Composable
internal fun ReportTitleBar(
    title: String,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(AppIcons.ArrowBack, contentDescription = stringResource(Res.string.nav_back))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun ColumnScope.InProgress(
    state: ReportUiState,
    content: ReportContent.InProgress,
    onOpenCard: (String) -> Unit,
) {
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(Res.string.report_in_progress), style = MaterialTheme.typography.titleMedium)
        if (LocalInspectionMode.current) {
            // Previews and screenshots draw a still bar: an endless animation never settles.
            LinearProgressIndicator(progress = { STILL_PROGRESS }, modifier = Modifier.fillMaxWidth())
        } else {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        Text(
            text =
                if (content.groups.isEmpty()) {
                    stringResource(Res.string.report_starting)
                } else {
                    stringResource(Res.string.report_in_progress_body)
                },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    // With no UPRN the report can only be at the postcode's centre, so say so while cards
    // arrive. With one, the precision is the server's to say, in the summary.
    if (state.uprn == null) PrecisionStatement(Precision.POSTCODE_CENTROID_ONLY, precisionNote = null)
    content.groups.forEach { group ->
        SectionHeading(stringResource(group.category.label))
        group.cards.forEach { card -> Card(card, onOpenCard) }
    }
    if (content.groups.isNotEmpty()) {
        Text(
            stringResource(Res.string.report_sources_pending),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ColumnScope.Complete(
    content: ReportContent.Complete,
    logoLoader: LogoLoader?,
    onOpenCard: (String) -> Unit,
    saveAndShare: (@Composable () -> Unit)?,
) {
    val report = content.report
    PrecisionStatement(report.precision, report.precisionNote)
    JurisdictionBanner(report.jurisdiction)
    SectionHeading(stringResource(Res.string.report_map_heading))
    val point = report.coordinates.wgs84
    ReportMap(LatLng(point.latitude, point.longitude), report.precision, content.cards)
    SectionHeading(stringResource(Res.string.report_counts_heading))
    SummaryCounts(report.summary)
    saveAndShare?.invoke()
    SectionHeading(stringResource(Res.string.report_cards_heading))
    content.cards.forEach { card -> Card(card, onOpenCard) }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    AttributionBlock(report.attributions, logoLoader = logoLoader)
}

@Composable
private fun Card(
    card: CatchCard,
    onOpenCard: (String) -> Unit,
) {
    CatchCardSummary(card, Modifier.fillMaxWidth(), onClick = { onOpenCard(card.id) })
}

@Composable
private fun ColumnScope.Failed(
    content: ReportContent.Failed,
    actions: ReportActions,
) {
    val error = content.error
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(Res.string.report_failed_heading), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(error.message), style = MaterialTheme.typography.bodyLarge)
        val seconds = content.retryInSeconds
        if (seconds != null) {
            Text(
                pluralStringResource(Res.plurals.error_retry_in, seconds.toInt(), seconds),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (error is UiError.Generic) {
            Text(
                stringResource(Res.string.report_failed_cards_discarded),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (error.action) {
            UiError.Action.EDIT_QUERY -> {
                Button(onClick = actions.onChangePostcode) { Text(stringResource(Res.string.action_change_postcode)) }
            }

            UiError.Action.OPEN_SETTINGS -> {
                Button(onClick = actions.onOpenSettings) { Text(stringResource(Res.string.action_open_settings)) }
                OutlinedButton(onClick = actions.onRetry) { Text(stringResource(Res.string.action_retry)) }
            }

            UiError.Action.RETRY -> {
                Button(onClick = actions.onRetry, enabled = content.canRetry) {
                    Text(stringResource(Res.string.action_retry))
                }
                TextButton(onClick = actions.onChangePostcode) {
                    Text(stringResource(Res.string.action_change_postcode))
                }
            }

            UiError.Action.NONE -> {
                TextButton(onClick = actions.onChangePostcode) {
                    Text(stringResource(Res.string.action_change_postcode))
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
}

/** How far the still progress bar in previews and screenshots is drawn. */
private const val STILL_PROGRESS = 0.4f
