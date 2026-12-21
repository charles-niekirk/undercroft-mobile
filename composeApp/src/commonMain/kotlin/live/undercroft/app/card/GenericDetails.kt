package live.undercroft.app.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import live.undercroft.app.resources.Res
import live.undercroft.app.resources.card_detail_item_number
import live.undercroft.app.resources.card_detail_value_no
import live.undercroft.app.resources.card_detail_value_none
import live.undercroft.app.resources.card_detail_value_not_given
import live.undercroft.app.resources.card_detail_value_yes
import org.jetbrains.compose.resources.stringResource

private val IndentPerLevel = 16.dp

/**
 * The fallback for any card's `details`: the nested key and value lines, in the API's order. It
 * knows no card's shape, so it works for every card id and every unexpected shape.
 */
@Composable
internal fun GenericDetails(
    rows: List<DetailRow>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            val indent = Modifier.padding(start = IndentPerLevel * row.depth)
            when (row) {
                is DetailRow.Group -> {
                    Text(
                        text = row.label.text(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = indent.padding(top = 4.dp).semantics { heading() },
                    )
                }

                is DetailRow.Entry -> {
                    Row(
                        modifier = indent.fillMaxWidth().semantics(mergeDescendants = true) {},
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = row.label.text(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = row.value.text(),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailLabel.text(): String =
    when (this) {
        is DetailLabel.Field -> text
        is DetailLabel.Item -> stringResource(Res.string.card_detail_item_number, number)
    }

@Composable
private fun DetailValue.text(): String =
    when (this) {
        is DetailValue.Text -> {
            text
        }

        is DetailValue.Flag -> {
            stringResource(
                if (value) Res.string.card_detail_value_yes else Res.string.card_detail_value_no,
            )
        }

        DetailValue.Empty -> {
            stringResource(Res.string.card_detail_value_none)
        }

        DetailValue.Missing -> {
            stringResource(Res.string.card_detail_value_not_given)
        }
    }
