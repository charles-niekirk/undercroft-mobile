package live.undercroft.app.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.allCaps
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.then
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
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import live.undercroft.app.resources.Res
import live.undercroft.app.resources.search_get_report
import live.undercroft.app.resources.search_intro
import live.undercroft.app.resources.search_postcode_field
import live.undercroft.app.resources.search_postcode_hint
import live.undercroft.app.resources.search_postcode_shape_hint
import live.undercroft.app.resources.search_title
import org.jetbrains.compose.resources.stringResource

/**
 * The Search tab's first screen: a postcode field and "Get report". The postcode is tidied
 * ([Postcode.normalise]) and sent as typed; the server decides whether it is valid.
 *
 * @param onGetReport Called with the normalised postcode.
 */
@Composable
internal fun SearchScreen(
    onGetReport: (postcode: String) -> Unit,
    modifier: Modifier = Modifier,
    postcode: TextFieldState = rememberTextFieldState(),
) {
    val submit = {
        val normalised = Postcode.normalise(postcode.text.toString())
        if (normalised.isNotEmpty()) onGetReport(normalised)
    }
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
                text = stringResource(Res.string.search_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(Res.string.search_intro), style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                state = postcode,
                label = { Text(stringResource(Res.string.search_postcode_field)) },
                supportingText = {
                    val hint =
                        if (Postcode.shouldHintShape(postcode.text.toString())) {
                            Res.string.search_postcode_shape_hint
                        } else {
                            Res.string.search_postcode_hint
                        }
                    Text(stringResource(hint))
                },
                inputTransformation = PostcodeTransformation,
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Search,
                    ),
                onKeyboardAction = { submit() },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = submit, enabled = postcode.text.isNotBlank()) {
                Text(stringResource(Res.string.search_get_report))
            }
        }
    }
}

/**
 * Upper-cases what is typed (postcodes are ASCII, so a fixed locale is right) and keeps it to
 * room for the longest postcode with a few stray spaces.
 */
private val PostcodeTransformation =
    InputTransformation.allCaps(Locale("en-GB")).then(InputTransformation.maxLengthTrim(MAX_LENGTH))

private const val MAX_LENGTH = 12
