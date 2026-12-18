package live.undercroft.designsystem.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import live.undercroft.designsystem.resources.Res
import live.undercroft.designsystem.resources.jurisdiction_england
import live.undercroft.designsystem.resources.jurisdiction_fallback_message
import live.undercroft.designsystem.resources.jurisdiction_northern_ireland
import live.undercroft.designsystem.resources.jurisdiction_scotland
import live.undercroft.designsystem.resources.jurisdiction_unrecognised
import live.undercroft.designsystem.resources.jurisdiction_wales
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import undercroft.client.model.Country
import undercroft.client.model.Jurisdiction

/**
 * The coverage banner for Wales, Scotland and Northern Ireland: a heading for the country and
 * the API's `banner_message`, unchanged. England draws nothing unless the API sends a banner.
 */
@Composable
fun JurisdictionBanner(
    jurisdiction: Jurisdiction,
    modifier: Modifier = Modifier,
) {
    if (!jurisdiction.hasBanner()) return
    val message = jurisdiction.bannerMessage ?: stringResource(Res.string.jurisdiction_fallback_message)
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(ReportIcons.Map, contentDescription = null, modifier = Modifier.size(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(jurisdictionHeading(jurisdiction.country)),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(message, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Whether [JurisdictionBanner] draws anything: outside England, or when the API sent a banner. */
fun Jurisdiction.hasBanner(): Boolean = country != Country.ENGLAND || bannerMessage != null

private fun jurisdictionHeading(country: Country): StringResource =
    when (country) {
        Country.WALES -> Res.string.jurisdiction_wales
        Country.SCOTLAND -> Res.string.jurisdiction_scotland
        Country.NORTHERN_IRELAND -> Res.string.jurisdiction_northern_ireland
        Country.ENGLAND -> Res.string.jurisdiction_england
        Country.UNRECOGNISED -> Res.string.jurisdiction_unrecognised
    }
