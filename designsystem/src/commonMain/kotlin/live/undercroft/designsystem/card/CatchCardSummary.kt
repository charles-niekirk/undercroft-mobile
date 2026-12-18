package live.undercroft.designsystem.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import live.undercroft.designsystem.UndercroftTheme
import live.undercroft.designsystem.resources.Res
import live.undercroft.designsystem.resources.card_open_data_caveat
import live.undercroft.designsystem.resources.card_unrecognised_note
import live.undercroft.designsystem.severity.SeverityLabel
import org.jetbrains.compose.resources.stringResource
import undercroft.client.model.CatchCard
import undercroft.client.model.Severity

/**
 * One Catch Card in a report: its severity (icon, label and colour), title, summary, every
 * caveat, and a stale badge when its data is stale. An `UNAVAILABLE` card is drawn by
 * [UnavailableCard], so this is the one entry point for any card.
 *
 * - A `CLEAR` card reads "Nothing recorded" with an empty circle, never a tick or green, and
 *   always carries the open-data caveat (added here if the API ever leaves it out).
 * - An `UNRECOGNISED` severity, from a newer API, is shown as an unrecognised result, never as
 *   clear.
 *
 * [onClick], when given, makes the card tappable (to open its detail).
 */
@Composable
fun CatchCardSummary(
    card: CatchCard,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    if (card.severity == Severity.UNAVAILABLE) {
        UnavailableCard(card = card, modifier = modifier, onClick = onClick)
        return
    }
    val colors = UndercroftTheme.severityPalette.of(card.severity)
    val openDataCaveat = stringResource(Res.string.card_open_data_caveat)
    CardFrame(accent = colors.accent, dashed = false, onClick = onClick, modifier = modifier) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            SeverityLabel(card.severity)
            if (card.provenance.stale) StaleBadge()
        }
        Text(card.title, style = MaterialTheme.typography.titleMedium)
        Text(card.summary, style = MaterialTheme.typography.bodyMedium)
        if (card.severity == Severity.UNRECOGNISED) {
            Text(
                stringResource(Res.string.card_unrecognised_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Caveats(displayedCaveats(card, openDataCaveat))
    }
}

/**
 * The caveats to show for [card]: its own, in order, with the open-data caveat first on a
 * `CLEAR` card that arrived without it.
 */
internal fun displayedCaveats(
    card: CatchCard,
    openDataCaveat: String,
): List<String> =
    if (card.severity == Severity.CLEAR && openDataCaveat !in card.caveats) {
        listOf(openDataCaveat) + card.caveats
    } else {
        card.caveats
    }
