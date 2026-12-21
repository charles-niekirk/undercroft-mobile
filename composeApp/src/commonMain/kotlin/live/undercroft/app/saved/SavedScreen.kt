package live.undercroft.app.saved

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import live.undercroft.app.resources.Res
import live.undercroft.app.resources.saved_id_field
import live.undercroft.app.resources.saved_id_hint
import live.undercroft.app.resources.saved_id_shape_hint
import live.undercroft.app.resources.saved_intro
import live.undercroft.app.resources.saved_open
import live.undercroft.app.resources.saved_title
import org.jetbrains.compose.resources.stringResource

/**
 * The Saved tab's first screen: a field for a saved report's id and "Open saved report". What
 * is pasted may be a whole shared message: the first `rpt_…` id in it is used.
 *
 * @param onOpen Called with the id found in the field.
 */
@Composable
internal fun SavedScreen(
    onOpen: (id: String) -> Unit,
    modifier: Modifier = Modifier,
    reportId: TextFieldState = rememberTextFieldState(),
) {
    val found = SavedReportId.extract(reportId.text.toString())
    val submit = { if (found != null) onOpen(found) }
    Surface(modifier = modifier) {
        Column(
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(Res.string.saved_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(Res.string.saved_intro), style = MaterialTheme.typography.bodyMedium)
            val misshapen = reportId.text.isNotBlank() && found == null
            OutlinedTextField(
                state = reportId,
                label = { Text(stringResource(Res.string.saved_id_field)) },
                supportingText = {
                    Text(stringResource(if (misshapen) Res.string.saved_id_shape_hint else Res.string.saved_id_hint))
                },
                isError = misshapen,
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Go,
                    ),
                onKeyboardAction = { submit() },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = { submit() }, enabled = found != null) {
                Text(stringResource(Res.string.saved_open))
            }
        }
    }
}
