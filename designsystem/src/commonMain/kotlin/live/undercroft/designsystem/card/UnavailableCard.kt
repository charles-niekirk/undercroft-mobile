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
import live.undercroft.designsystem.resources.unavailable_not_clear
import live.undercroft.designsystem.resources.unavailable_reason_no_property_match
import live.undercroft.designsystem.resources.unavailable_reason_not_configured
import live.undercroft.designsystem.resources.unavailable_reason_out_of_jurisdiction
import live.undercroft.designsystem.resources.unavailable_reason_rate_limited
import live.undercroft.designsystem.resources.unavailable_reason_timeout
import live.undercroft.designsystem.resources.unavailable_reason_unrecognised
import live.undercroft.designsystem.resources.unavailable_reason_upstream_error
import live.undercroft.designsystem.severity.SeverityLabel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import undercroft.client.model.CatchCard
import undercroft.client.model.Severity
import undercroft.client.model.UnavailableReason

/**
 * An `UNAVAILABLE` card: "Not checked", a dashed outline, its reason in words, the API's
 * summary, and a line saying it is not a clear result. `NO_PROPERTY_MATCH` reads differently
 * from `OUT_OF_JURISDICTION` and `UPSTREAM_ERROR`; an unknown or missing reason reads "Reason
 * not recognised". [CatchCardSummary] delegates here, so callers rarely need this directly.
 */
@Composable
fun UnavailableCard(
    card: CatchCard,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = UndercroftTheme.severityPalette.of(Severity.UNAVAILABLE)
    CardFrame(accent = colors.accent, dashed = true, onClick = onClick, modifier = modifier) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            SeverityLabel(Severity.UNAVAILABLE)
            Text(
                stringResource(unavailableReasonLabel(card.unavailableReason)),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (card.provenance.stale) StaleBadge()
        }
        Text(card.title, style = MaterialTheme.typography.titleMedium)
        Text(card.summary, style = MaterialTheme.typography.bodyMedium)
        Text(
            stringResource(Res.string.unavailable_not_clear),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Caveats(card.caveats)
    }
}

/** The words for an unavailable reason. A missing reason reads as an unrecognised one. */
fun unavailableReasonLabel(reason: UnavailableReason?): StringResource =
    when (reason) {
        UnavailableReason.UPSTREAM_ERROR -> Res.string.unavailable_reason_upstream_error
        UnavailableReason.TIMEOUT -> Res.string.unavailable_reason_timeout
        UnavailableReason.RATE_LIMITED -> Res.string.unavailable_reason_rate_limited
        UnavailableReason.OUT_OF_JURISDICTION -> Res.string.unavailable_reason_out_of_jurisdiction
        UnavailableReason.NOT_CONFIGURED -> Res.string.unavailable_reason_not_configured
        UnavailableReason.NO_PROPERTY_MATCH -> Res.string.unavailable_reason_no_property_match
        UnavailableReason.UNRECOGNISED, null -> Res.string.unavailable_reason_unrecognised
    }
