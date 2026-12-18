package live.undercroft.designsystem.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import live.undercroft.designsystem.resources.Res
import live.undercroft.designsystem.resources.precision_building_body
import live.undercroft.designsystem.resources.precision_building_title
import live.undercroft.designsystem.resources.precision_centroid_body
import live.undercroft.designsystem.resources.precision_centroid_title
import live.undercroft.designsystem.resources.precision_note_outside_great_britain
import live.undercroft.designsystem.resources.precision_note_unrecognised
import live.undercroft.designsystem.resources.precision_note_uprn_lookup_unavailable
import live.undercroft.designsystem.resources.precision_note_uprn_not_found
import live.undercroft.designsystem.resources.precision_note_uprn_not_in_postcode
import live.undercroft.designsystem.resources.precision_unrecognised_body
import live.undercroft.designsystem.resources.precision_unrecognised_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import undercroft.client.model.Precision
import undercroft.client.model.PrecisionFallback
import undercroft.client.model.PrecisionNote

/**
 * Where the report was matched: at the chosen building (`BUILDING_UPRN`) or at this postcode's
 * centre (`POSTCODE_CENTROID_ONLY`). When a UPRN was given but not used, [precisionNote] adds
 * a heading for its reason and the API's message, word for word. An unrecognised precision
 * never claims the building.
 */
@Composable
fun PrecisionStatement(
    precision: Precision,
    precisionNote: PrecisionNote?,
    modifier: Modifier = Modifier,
) {
    val (title, body) =
        when (precision) {
            Precision.BUILDING_UPRN -> {
                Res.string.precision_building_title to Res.string.precision_building_body
            }

            Precision.POSTCODE_CENTROID_ONLY -> {
                Res.string.precision_centroid_title to
                    Res.string.precision_centroid_body
            }

            Precision.UNRECOGNISED -> {
                Res.string.precision_unrecognised_title to Res.string.precision_unrecognised_body
            }
        }
    val icon = if (precision == Precision.BUILDING_UPRN) ReportIcons.Place else ReportIcons.Centre
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (precisionNote != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier.semantics(mergeDescendants = true) {},
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        stringResource(precisionNoteHeading(precisionNote.reason)),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        precisionNote.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** The heading for a precision note's reason. */
fun precisionNoteHeading(reason: PrecisionFallback): StringResource =
    when (reason) {
        PrecisionFallback.UPRN_NOT_FOUND -> Res.string.precision_note_uprn_not_found
        PrecisionFallback.UPRN_NOT_IN_POSTCODE -> Res.string.precision_note_uprn_not_in_postcode
        PrecisionFallback.OUTSIDE_GREAT_BRITAIN -> Res.string.precision_note_outside_great_britain
        PrecisionFallback.UPRN_LOOKUP_UNAVAILABLE -> Res.string.precision_note_uprn_lookup_unavailable
        PrecisionFallback.UNRECOGNISED -> Res.string.precision_note_unrecognised
    }
