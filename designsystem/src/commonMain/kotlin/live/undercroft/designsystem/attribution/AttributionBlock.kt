package live.undercroft.designsystem.attribution

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import live.undercroft.designsystem.resources.Res
import live.undercroft.designsystem.resources.attributions_heading
import org.jetbrains.compose.resources.stringResource
import undercroft.client.model.Attribution

/**
 * The report's credits, as the API gives them, in order and unmodified. Show it wherever cards
 * are shown.
 *
 * Ofcom's "Powered by Ofcom API" attribution carries the logo's address as its `url`. With a
 * [logoLoader], the logo is fetched from there and drawn, with the attribution's text as its
 * description; without one, or if the fetch fails, the text is shown. Every other attribution
 * (Ofcom's disclaimer included) is its text, linked to its `url` when it has one.
 */
@Composable
fun AttributionBlock(
    attributions: List<Attribution>,
    modifier: Modifier = Modifier,
    logoLoader: LogoLoader? = null,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(Res.string.attributions_heading),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        attributions.forEach { attribution ->
            val logoUrl = attribution.ofcomLogoUrl()
            if (logoUrl != null) {
                OfcomLogo(attribution, logoUrl, logoLoader)
            } else {
                AttributionText(attribution)
            }
        }
    }
}

/** The text of Ofcom's logo attribution, which must be shown as written. */
internal const val OFCOM_LOGO_TEXT = "Powered by Ofcom API"

/** The logo's address, if this is Ofcom's logo attribution with an https address. */
internal fun Attribution.ofcomLogoUrl(): String? = url?.takeIf { text == OFCOM_LOGO_TEXT && it.startsWith("https://") }

@Composable
private fun OfcomLogo(
    attribution: Attribution,
    url: String,
    logoLoader: LogoLoader?,
) {
    val logo by produceState<ImageBitmap?>(null, url, logoLoader) {
        value = logoLoader?.load(url)
    }
    val image = logo
    if (image == null) {
        AttributionText(Attribution(text = attribution.text))
    } else {
        Image(
            bitmap = image,
            contentDescription = attribution.text,
            contentScale = ContentScale.Fit,
            modifier = Modifier.height(LogoHeight),
        )
    }
}

private val LogoHeight = 40.dp

// Links keep the text's own style (Compose's default would colour and underline every credit).
private val PlainLink = TextLinkStyles(SpanStyle())

@Composable
private fun AttributionText(attribution: Attribution) {
    val url = attribution.url
    Text(
        buildAnnotatedString {
            if (url == null) {
                append(attribution.text)
            } else {
                // Tappable and announced as a link, but not underlined: every credit has one.
                withLink(LinkAnnotation.Url(url, PlainLink)) { append(attribution.text) }
            }
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
