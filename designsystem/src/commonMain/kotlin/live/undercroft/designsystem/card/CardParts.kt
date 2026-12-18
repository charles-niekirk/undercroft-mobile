package live.undercroft.designsystem.card

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import live.undercroft.designsystem.resources.Res
import live.undercroft.designsystem.resources.card_caveats_heading
import live.undercroft.designsystem.resources.card_stale
import live.undercroft.designsystem.severity.SeverityIcons
import org.jetbrains.compose.resources.stringResource

private val CardCorner = 12.dp
private val AccentStripe = 6.dp

/**
 * A card's frame. A rated card has a solid edge in its severity's [accent]; an unavailable one
 * has a dashed outline instead, because no check was made.
 */
@Composable
internal fun CardFrame(
    accent: Color,
    dashed: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    val outline = MaterialTheme.colorScheme.outlineVariant
    val frameModifier =
        if (dashed) {
            modifier.drawWithContent {
                drawContent()
                val width = 1.5.dp.toPx()
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(width / 2, width / 2),
                    size = Size(size.width - width, size.height - width),
                    cornerRadius = CornerRadius(CardCorner.toPx()),
                    style =
                        Stroke(
                            width = width,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                        ),
                )
            }
        } else {
            modifier
        }
    val border = if (dashed) null else BorderStroke(1.dp, outline)
    val body: @Composable () -> Unit = {
        val stripe = if (dashed) 0.dp else AccentStripe
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        if (stripe > 0.dp) drawRect(accent, size = Size(stripe.toPx(), size.height))
                    }.padding(start = stripe)
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
    if (onClick == null) {
        Surface(
            modifier = frameModifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = border,
            content = body,
        )
    } else {
        Surface(
            onClick = onClick,
            modifier = frameModifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = border,
            content = body,
        )
    }
}

/** The card's caveats, always shown in full: they are part of the finding, not a footnote. */
@Composable
internal fun Caveats(
    caveats: List<String>,
    modifier: Modifier = Modifier,
) {
    if (caveats.isEmpty()) return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(Res.string.card_caveats_heading),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        caveats.forEach { caveat ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .padding(top = 7.dp)
                        .size(4.dp)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape),
                )
                Text(
                    caveat,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Marks a stale result: past its cache lifetime, served only because the source failed. High
 * contrast and worded, so it is seen.
 */
@Composable
fun StaleBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(SeverityIcons.Clock, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(stringResource(Res.string.card_stale), style = MaterialTheme.typography.labelMedium)
        }
    }
}
