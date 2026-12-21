package live.undercroft.app.address

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import live.undercroft.app.report.message
import live.undercroft.app.resources.Res
import live.undercroft.app.resources.action_change_postcode
import live.undercroft.app.resources.action_open_settings
import live.undercroft.app.resources.action_retry
import live.undercroft.app.resources.address_building_uprn
import live.undercroft.app.resources.address_centroid_only
import live.undercroft.app.resources.address_confidence_lower
import live.undercroft.app.resources.address_confidence_unknown
import live.undercroft.app.resources.address_energy_band
import live.undercroft.app.resources.address_failed_heading
import live.undercroft.app.resources.address_intro
import live.undercroft.app.resources.address_list_heading
import live.undercroft.app.resources.address_loading
import live.undercroft.app.resources.address_no_uprn
import live.undercroft.app.resources.address_none
import live.undercroft.app.resources.address_skipped
import live.undercroft.app.resources.address_source_not_checked
import live.undercroft.app.resources.address_sources_heading
import live.undercroft.app.resources.address_title
import live.undercroft.app.resources.address_title_postcode
import live.undercroft.app.resources.address_unchecked
import live.undercroft.app.resources.address_uprn_line
import live.undercroft.app.resources.address_use_centre
import live.undercroft.app.resources.address_use_centre_body
import live.undercroft.app.resources.error_retry_in
import live.undercroft.app.resources.nav_back
import live.undercroft.app.search.AddressPickerKey
import live.undercroft.app.ui.AppIcons
import live.undercroft.core.error.UiError
import live.undercroft.designsystem.attribution.AttributionBlock
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import undercroft.client.model.AddressList
import undercroft.client.model.AddressNotice
import undercroft.client.model.PickerAddress
import undercroft.client.model.Precision
import undercroft.client.model.UprnConfidence

/**
 * The address picker for [key]'s postcode. Its ViewModel belongs to this nav entry: leaving the
 * screen clears it and cancels the request.
 *
 * @param onChoose Called with the chosen building's UPRN, or `null` for the postcode's centre.
 * @param onChangePostcode Back to the postcode field.
 */
@Composable
internal fun AddressPickerScreen(
    key: AddressPickerKey,
    onBack: () -> Unit,
    onChoose: (uprn: String?) -> Unit,
    onChangePostcode: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddressPickerViewModel =
        assistedMetroViewModel<AddressPickerViewModel, AddressPickerViewModel.Factory> { create(key) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AddressPickerContent(
        state = state,
        actions =
            AddressPickerActions(
                onBack = onBack,
                onChooseUprn = { uprn -> onChoose(uprn) },
                onUseCentre = { onChoose(null) },
                onRetry = viewModel::retry,
                onOpenSettings = viewModel::openSettings,
                onChangePostcode = onChangePostcode,
            ),
        modifier = modifier.fillMaxSize(),
    )
}

/** What the address picker can ask for. */
internal class AddressPickerActions(
    val onBack: () -> Unit,
    val onChooseUprn: (uprn: String) -> Unit,
    val onUseCentre: () -> Unit,
    val onRetry: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onChangePostcode: () -> Unit,
)

/**
 * The picker for [state], without its ViewModel (screenshot tests draw this). It is as tall as
 * its content unless [modifier] says otherwise, and scrolls.
 */
@Composable
internal fun AddressPickerContent(
    state: AddressPickerUiState,
    actions: AddressPickerActions,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier) {
        Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
            TitleBar(state.postcode, actions.onBack)
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (val content = state.content) {
                    AddressContent.Loading -> loading()
                    is AddressContent.Loaded -> loaded(content.list, actions)
                    is AddressContent.Failed -> failed(content, actions)
                }
            }
        }
    }
}

@Composable
private fun TitleBar(
    postcode: String,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(AppIcons.ArrowBack, contentDescription = stringResource(Res.string.nav_back))
        }
        Column(Modifier.semantics(mergeDescendants = true) { heading() }) {
            Text(stringResource(Res.string.address_title), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(Res.string.address_title_postcode, postcode),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun LazyListScope.loading() {
    item {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (LocalInspectionMode.current) {
                // Previews and screenshots draw a still ring: an endless animation never settles.
                CircularProgressIndicator(progress = { STILL_PROGRESS }, modifier = Modifier.size(24.dp))
            } else {
                CircularProgressIndicator(Modifier.size(24.dp))
            }
            Text(stringResource(Res.string.address_loading), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

private fun LazyListScope.loaded(
    list: AddressList,
    actions: AddressPickerActions,
) {
    item { Text(stringResource(Res.string.address_intro), style = MaterialTheme.typography.bodyMedium) }
    item { UseCentre(actions.onUseCentre) }
    val notes = sourceNotes(list.sources)
    if (notes.isNotEmpty()) item { SourceNotes(notes) }
    item {
        Text(
            stringResource(Res.string.address_list_heading),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
    }
    if (list.addresses.isEmpty()) {
        item { Text(stringResource(Res.string.address_none), style = MaterialTheme.typography.bodyMedium) }
    }
    itemsIndexed(list.addresses) { _, address -> AddressRow(address, actions.onChooseUprn) }
    list.addressNotice?.let { notice -> item { AddressNoticeBlock(notice) } }
    item { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) }
    item { AttributionBlock(list.attributions) }
}

private fun LazyListScope.failed(
    content: AddressContent.Failed,
    actions: AddressPickerActions,
) {
    val error = content.error
    item {
        Column(
            modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(Res.string.address_failed_heading), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(error.message), style = MaterialTheme.typography.bodyLarge)
            val seconds = content.retryInSeconds
            if (seconds != null) {
                Text(
                    pluralStringResource(Res.plurals.error_retry_in, seconds.toInt(), seconds),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
    item {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (error.action) {
                UiError.Action.EDIT_QUERY -> {
                    Button(onClick = actions.onChangePostcode) {
                        Text(stringResource(Res.string.action_change_postcode))
                    }
                }

                UiError.Action.OPEN_SETTINGS -> {
                    Button(onClick = actions.onOpenSettings) { Text(stringResource(Res.string.action_open_settings)) }
                    OutlinedButton(onClick = actions.onRetry) { Text(stringResource(Res.string.action_retry)) }
                }

                UiError.Action.RETRY, UiError.Action.NONE -> {
                    if (error.action == UiError.Action.RETRY) {
                        Button(onClick = actions.onRetry, enabled = content.canRetry) {
                            Text(stringResource(Res.string.action_retry))
                        }
                    }
                    // The lookup is only for choosing a building, so a report at the postcode's
                    // centre is still on offer.
                    OutlinedButton(onClick = actions.onUseCentre) {
                        Text(stringResource(Res.string.address_use_centre))
                    }
                    TextButton(onClick = actions.onChangePostcode) {
                        Text(stringResource(Res.string.action_change_postcode))
                    }
                }
            }
        }
    }
}

@Composable
private fun UseCentre(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.address_use_centre), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(Res.string.address_use_centre_body), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SourceNotes(notes: List<SourceNote>) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(Res.string.address_sources_heading),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() },
            )
            notes.forEach { note ->
                val text =
                    when (note) {
                        is SourceNote.NotChecked -> {
                            stringResource(
                                Res.string.address_source_not_checked,
                                stringResource(note.source.label),
                                stringResource(note.reason.label),
                            )
                        }

                        is SourceNote.Skipped -> {
                            pluralStringResource(Res.plurals.address_skipped, note.count, note.count)
                        }

                        is SourceNote.ConfidenceUnchecked -> {
                            pluralStringResource(Res.plurals.address_unchecked, note.count, note.count)
                        }
                    }
                Text(text, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun AddressRow(
    address: PickerAddress,
    onChoose: (uprn: String) -> Unit,
) {
    val uprn = address.uprn
    val text = address.text()
    val title = text ?: uprn?.let { stringResource(Res.string.address_building_uprn, it) }
    // An entry with neither text nor a UPRN has nothing to show or to choose.
    if (title == null) return
    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (text != null && uprn != null) {
                Text(
                    stringResource(Res.string.address_uprn_line, uprn),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            address.energyBand?.let { band ->
                Text(
                    stringResource(Res.string.address_energy_band, band),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ConfidenceNote(address.uprnConfidence)
            if (uprn == null) {
                Text(
                    stringResource(Res.string.address_no_uprn),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (address.precision == Precision.POSTCODE_CENTROID_ONLY) {
                Text(
                    stringResource(Res.string.address_centroid_only),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (uprn == null) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
            content = body,
        )
    } else {
        Surface(
            onClick = { onChoose(uprn) },
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
            content = body,
        )
    }
}

/** `LOWER` is flagged with an icon and words, never colour alone; a stated-unknown origin is said plainly. */
@Composable
private fun ConfidenceNote(confidence: UprnConfidence?) {
    when (confidence) {
        UprnConfidence.LOWER -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                Icon(
                    AppIcons.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.tertiary,
                )
                Text(stringResource(Res.string.address_confidence_lower), style = MaterialTheme.typography.bodySmall)
            }
        }

        UprnConfidence.UNKNOWN, UprnConfidence.UNRECOGNISED -> {
            Text(
                stringResource(Res.string.address_confidence_unknown),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        UprnConfidence.ASSESSOR, null -> {
            Spacer(Modifier)
        }
    }
}

/** The register's notice, with the addresses, unmodified (its licence asks for it to go with them). */
@Composable
private fun AddressNoticeBlock(notice: AddressNotice) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            buildAnnotatedString { withLink(LinkAnnotation.Url(notice.url)) { append(notice.title) } },
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            notice.text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** How far the still progress ring in previews and screenshots is drawn. */
private const val STILL_PROGRESS = 0.4f
