package live.undercroft.designsystem.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import live.undercroft.designsystem.UndercroftTheme
import live.undercroft.designsystem.resources.Res
import live.undercroft.designsystem.resources.summary_count_description
import live.undercroft.designsystem.severity.SeverityStyle
import org.jetbrains.compose.resources.stringResource
import undercroft.client.model.Severity
import undercroft.client.model.Summary

/**
 * The report's counts: serious, worth checking, for information and nothing recorded, then,
 * set apart below a rule, not checked. Unavailable checks are never added to the others.
 */
@Composable
fun SummaryCounts(
    summary: Summary,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SeverityCount(Severity.RED, summary.red)
            SeverityCount(Severity.AMBER, summary.amber)
            SeverityCount(Severity.INFO, summary.info)
            SeverityCount(Severity.CLEAR, summary.clear)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SeverityCount(Severity.UNAVAILABLE, summary.unavailable)
    }
}

/** One count: the severity's icon, the number and its label, on the severity's colour. */
@Composable
fun SeverityCount(
    severity: Severity,
    count: Int,
    modifier: Modifier = Modifier,
) {
    val style = SeverityStyle.of(severity)
    val colors = UndercroftTheme.severityPalette.of(severity)
    val label = stringResource(style.label)
    val description = stringResource(Res.string.summary_count_description, count, label)
    Surface(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        shape = MaterialTheme.shapes.small,
        color = colors.container,
        contentColor = colors.onContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(style.icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
            Text(
                count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}
