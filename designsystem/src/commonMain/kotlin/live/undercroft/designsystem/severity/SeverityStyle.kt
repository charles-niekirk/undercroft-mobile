package live.undercroft.designsystem.severity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import live.undercroft.designsystem.UndercroftTheme
import live.undercroft.designsystem.resources.Res
import live.undercroft.designsystem.resources.severity_amber
import live.undercroft.designsystem.resources.severity_clear
import live.undercroft.designsystem.resources.severity_info
import live.undercroft.designsystem.resources.severity_red
import live.undercroft.designsystem.resources.severity_unavailable
import live.undercroft.designsystem.resources.severity_unrecognised
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import undercroft.client.model.Severity

/**
 * How a severity looks: a label, an icon and (from the theme's [SeverityPalette]) a colour.
 * The three always go together, so severity never rests on colour alone.
 */
enum class SeverityStyle(
    val label: StringResource,
    val icon: ImageVector,
) {
    Red(Res.string.severity_red, SeverityIcons.WarningFilled),
    Amber(Res.string.severity_amber, SeverityIcons.WarningOutlined),
    Info(Res.string.severity_info, SeverityIcons.Info),
    Clear(Res.string.severity_clear, SeverityIcons.CircleOutlined),
    Unavailable(Res.string.severity_unavailable, SeverityIcons.CircleDashed),
    Unrecognised(Res.string.severity_unrecognised, SeverityIcons.Unknown),
    ;

    companion object {
        fun of(severity: Severity): SeverityStyle =
            when (severity) {
                Severity.RED -> Red
                Severity.AMBER -> Amber
                Severity.INFO -> Info
                Severity.CLEAR -> Clear
                Severity.UNAVAILABLE -> Unavailable
                Severity.UNRECOGNISED -> Unrecognised
            }
    }
}

/** A severity's icon and label on its container colour, e.g. "⚠ Serious". */
@Composable
fun SeverityLabel(
    severity: Severity,
    modifier: Modifier = Modifier,
) {
    val style = SeverityStyle.of(severity)
    val colors = UndercroftTheme.severityPalette.of(severity)
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.small,
        color = colors.container,
        contentColor = colors.onContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The label says it in words, so the icon is decorative.
            Icon(style.icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
            Text(stringResource(style.label), style = MaterialTheme.typography.labelLarge)
        }
    }
}
