package live.undercroft.app.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import live.undercroft.app.report.ReportUiState
import live.undercroft.app.report.card
import live.undercroft.app.resources.Res
import live.undercroft.app.resources.card_detail_cached_no
import live.undercroft.app.resources.card_detail_cached_yes
import live.undercroft.app.resources.card_detail_details_heading
import live.undercroft.app.resources.card_detail_distance_value
import live.undercroft.app.resources.card_detail_licence_ogl
import live.undercroft.app.resources.card_detail_link_open
import live.undercroft.app.resources.card_detail_missing_body
import live.undercroft.app.resources.card_detail_missing_heading
import live.undercroft.app.resources.card_detail_months_short
import live.undercroft.app.resources.card_detail_provenance_heading
import live.undercroft.app.resources.card_detail_row_cached
import live.undercroft.app.resources.card_detail_row_data_as_of
import live.undercroft.app.resources.card_detail_row_dataset
import live.undercroft.app.resources.card_detail_row_distance
import live.undercroft.app.resources.card_detail_row_licence
import live.undercroft.app.resources.card_detail_row_link
import live.undercroft.app.resources.card_detail_row_match
import live.undercroft.app.resources.card_detail_row_retrieved
import live.undercroft.app.resources.card_detail_row_source
import live.undercroft.app.resources.card_detail_row_stale
import live.undercroft.app.resources.card_detail_stale_body
import live.undercroft.app.resources.card_detail_stale_heading
import live.undercroft.app.resources.card_detail_stale_no
import live.undercroft.app.resources.card_detail_stale_yes
import live.undercroft.app.resources.card_detail_title
import live.undercroft.app.resources.card_detail_unavailable_heading
import live.undercroft.app.resources.card_detail_utc
import live.undercroft.app.resources.nav_back
import live.undercroft.app.ui.AppIcons
import live.undercroft.designsystem.card.CatchCardSummary
import live.undercroft.designsystem.card.StaleBadge
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import undercroft.client.model.CatchCard
import undercroft.client.model.Severity
import kotlin.math.roundToInt

/**
 * The detail of one card, read from the report ViewModel's [report] state by [cardId], so the
 * card is never copied into a key or saved. With no report open (the app was restored straight
 * to this screen) or no such card (the report failed and its cards were discarded), it says so.
 */
@Composable
internal fun CardDetailScreen(
    cardId: String,
    report: StateFlow<ReportUiState>?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    renderers: CardDetailsRenderers = DefaultCardDetailsRenderers,
) {
    val state = report?.collectAsStateWithLifecycle()?.value
    val uriHandler = LocalUriHandler.current
    CardDetailContent(
        card = state?.card(cardId),
        onBack = onBack,
        onOpenLink = { url -> uriHandler.openUri(url) },
        renderers = renderers,
        modifier = modifier.fillMaxSize(),
    )
}

/** The card detail for [card] without its state source (screenshot tests draw this). */
@Composable
internal fun CardDetailContent(
    card: CatchCard?,
    onBack: () -> Unit,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
    renderers: CardDetailsRenderers = DefaultCardDetailsRenderers,
) {
    Surface(modifier = modifier) {
        Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
            TitleBar(onBack)
            Column(
                modifier =
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (card == null) {
                    Missing()
                } else {
                    Detail(card, onOpenLink, renderers)
                }
            }
        }
    }
}

@Composable
private fun TitleBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(AppIcons.ArrowBack, contentDescription = stringResource(Res.string.nav_back))
        }
        Text(
            text = stringResource(Res.string.card_detail_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun Missing() {
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(Res.string.card_detail_missing_heading), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(Res.string.card_detail_missing_body), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ColumnScope.Detail(
    card: CatchCard,
    onOpenLink: (String) -> Unit,
    renderers: CardDetailsRenderers,
) {
    // The same card as in the report (severity, title, summary, every caveat), so its wording
    // rules (a CLEAR card's open-data caveat, "not checked") hold here too.
    CatchCardSummary(card, Modifier.fillMaxWidth())
    if (card.provenance.stale) StaleNotice()
    if (card.severity == Severity.UNAVAILABLE) UnavailableExplanation(card)
    ProvenanceSection(card, onOpenLink)
    DetailsSection(card, renderers)
}

/** A stale result, said in words with the badge, so it can't be missed or mistaken for fresh. */
@Composable
private fun StaleNotice() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(16.dp).semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StaleBadge()
            Text(
                stringResource(Res.string.card_detail_stale_heading),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(Res.string.card_detail_stale_body), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun UnavailableExplanation(card: CatchCard) {
    Section(stringResource(Res.string.card_detail_unavailable_heading)) {
        Text(
            stringResource(unavailableExplanation(card.unavailableReason)),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun ProvenanceSection(
    card: CatchCard,
    onOpenLink: (String) -> Unit,
) {
    val provenance = card.provenance
    val months = stringArrayResource(Res.array.card_detail_months_short)
    val utc = stringResource(Res.string.card_detail_utc)
    Section(stringResource(Res.string.card_detail_provenance_heading)) {
        // match_type and distance_metres are absent on an UNAVAILABLE card: no match was made.
        provenance.matchType?.let { type ->
            val words = matchWords(type)
            Fact(stringResource(Res.string.card_detail_row_match)) {
                Text(
                    stringResource(words.title),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(stringResource(words.meaning), style = MaterialTheme.typography.bodyMedium)
            }
        }
        provenance.distanceMetres?.let { metres ->
            Fact(stringResource(Res.string.card_detail_row_distance)) {
                Text(
                    stringResource(Res.string.card_detail_distance_value, metres.roundToInt()),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        Fact(stringResource(Res.string.card_detail_row_source)) {
            Text(stringResource(sourceName(provenance.sourceId)), style = MaterialTheme.typography.bodyLarge)
        }
        Fact(stringResource(Res.string.card_detail_row_dataset)) {
            Text(provenance.sourceDataset, style = MaterialTheme.typography.bodyLarge)
        }
        Fact(stringResource(Res.string.card_detail_row_link)) {
            Text(provenance.sourceUrl, style = MaterialTheme.typography.bodyMedium)
            if (provenance.sourceUrl.isWebLink()) {
                TextButton(onClick = { onOpenLink(provenance.sourceUrl) }) {
                    Text(stringResource(Res.string.card_detail_link_open))
                }
            }
        }
        Fact(stringResource(Res.string.card_detail_row_licence)) {
            val licence =
                if (provenance.licence == OGL_UK_3) {
                    stringResource(Res.string.card_detail_licence_ogl, provenance.licence)
                } else {
                    provenance.licence
                }
            Text(licence, style = MaterialTheme.typography.bodyLarge)
        }
        provenance.retrievedAt?.let { at ->
            Fact(stringResource(Res.string.card_detail_row_retrieved)) {
                Text("${formatInstantUtc(at, months)} $utc", style = MaterialTheme.typography.bodyLarge)
            }
        }
        provenance.dataAsOf?.let { date ->
            Fact(stringResource(Res.string.card_detail_row_data_as_of)) {
                Text(formatDate(date, months), style = MaterialTheme.typography.bodyLarge)
            }
        }
        Fact(stringResource(Res.string.card_detail_row_cached)) {
            val text = if (provenance.cached) Res.string.card_detail_cached_yes else Res.string.card_detail_cached_no
            Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
        }
        Fact(stringResource(Res.string.card_detail_row_stale)) {
            if (provenance.stale) {
                StaleBadge()
                Text(
                    stringResource(Res.string.card_detail_stale_yes),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            } else {
                Text(stringResource(Res.string.card_detail_stale_no), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun DetailsSection(
    card: CatchCard,
    renderers: CardDetailsRenderers,
) {
    val details = card.details
    if (details.isNullOrEmpty()) return
    Section(stringResource(Res.string.card_detail_details_heading)) {
        val renderer = renderers.forCard(card)
        if (renderer != null) {
            renderer.Render(card, Modifier.fillMaxWidth())
        } else {
            GenericDetails(flattenDetails(details))
        }
    }
}

@Composable
private fun Section(
    heading: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(heading, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        content()
    }
}

/** One labelled fact, the label above its value so long values wrap on a narrow screen. */
@Composable
private fun Fact(
    label: String,
    value: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        value()
    }
}
