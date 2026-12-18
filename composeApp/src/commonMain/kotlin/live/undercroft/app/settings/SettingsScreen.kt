package live.undercroft.app.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.drop
import live.undercroft.app.resources.Res
import live.undercroft.app.resources.settings_check_accepted
import live.undercroft.app.resources.settings_check_busy
import live.undercroft.app.resources.settings_check_busy_later
import live.undercroft.app.resources.settings_check_checking
import live.undercroft.app.resources.settings_check_failed
import live.undercroft.app.resources.settings_check_failed_status
import live.undercroft.app.resources.settings_check_no_key
import live.undercroft.app.resources.settings_check_refused
import live.undercroft.app.resources.settings_check_unreachable
import live.undercroft.app.resources.settings_key_check
import live.undercroft.app.resources.settings_key_field
import live.undercroft.app.resources.settings_key_heading
import live.undercroft.app.resources.settings_key_hide
import live.undercroft.app.resources.settings_key_intro
import live.undercroft.app.resources.settings_key_invalid_format
import live.undercroft.app.resources.settings_key_loading
import live.undercroft.app.resources.settings_key_none
import live.undercroft.app.resources.settings_key_remove
import live.undercroft.app.resources.settings_key_save
import live.undercroft.app.resources.settings_key_save_failed
import live.undercroft.app.resources.settings_key_saved
import live.undercroft.app.resources.settings_key_show
import live.undercroft.app.resources.settings_server_cleartext_hosts
import live.undercroft.app.resources.settings_server_debug_hint
import live.undercroft.app.resources.settings_server_field
import live.undercroft.app.resources.settings_server_heading
import live.undercroft.app.resources.settings_server_https_only
import live.undercroft.app.resources.settings_server_not_a_url
import live.undercroft.app.resources.settings_server_reset
import live.undercroft.app.resources.settings_server_save
import live.undercroft.app.resources.settings_title
import live.undercroft.core.client.KeyCheckResult
import live.undercroft.core.settings.BaseUrlProblem
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The Settings tab's first screen. */
@Composable
internal fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = metroViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsContent(
        state = state,
        keyField = viewModel.keyField,
        baseUrlField = viewModel.baseUrlField,
        actions =
            SettingsActions(
                onKeyEdited = viewModel::onKeyEdited,
                onSaveKey = viewModel::saveKey,
                onCheckKey = viewModel::checkKey,
                onRemoveKey = viewModel::removeKey,
                onBaseUrlEdited = viewModel::onBaseUrlEdited,
                onSaveBaseUrl = viewModel::saveBaseUrl,
                onResetBaseUrl = viewModel::resetBaseUrl,
            ),
        modifier = modifier,
    )
}

/** What the Settings screen can ask its ViewModel to do. */
internal class SettingsActions(
    val onKeyEdited: () -> Unit,
    val onSaveKey: () -> Unit,
    val onCheckKey: () -> Unit,
    val onRemoveKey: () -> Unit,
    val onBaseUrlEdited: () -> Unit,
    val onSaveBaseUrl: () -> Unit,
    val onResetBaseUrl: () -> Unit,
)

@Composable
internal fun SettingsContent(
    state: SettingsUiState,
    keyField: TextFieldState,
    baseUrlField: TextFieldState,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(Res.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            ApiKeySection(state, keyField, actions)
            HorizontalDivider()
            ServerSection(state, baseUrlField, actions)
        }
    }
}

@Composable
private fun ApiKeySection(
    state: SettingsUiState,
    keyField: TextFieldState,
    actions: SettingsActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeading(stringResource(Res.string.settings_key_heading))
        Text(stringResource(Res.string.settings_key_intro), style = MaterialTheme.typography.bodyMedium)
        Text(
            text =
                when (val saved = state.savedKey) {
                    SavedKey.Loading -> stringResource(Res.string.settings_key_loading)
                    SavedKey.None -> stringResource(Res.string.settings_key_none)
                    is SavedKey.Saved -> stringResource(Res.string.settings_key_saved, saved.masked)
                },
            style = MaterialTheme.typography.bodyLarge,
        )
        if (state.savedKey is SavedKey.Saved) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = actions.onCheckKey, enabled = state.keyCheck != KeyCheck.Checking) {
                    Text(stringResource(Res.string.settings_key_check))
                }
                TextButton(onClick = actions.onRemoveKey) {
                    Text(stringResource(Res.string.settings_key_remove))
                }
            }
            KeyCheckMessage(state.keyCheck)
        }
        KeyField(state, keyField, actions)
        Button(onClick = actions.onSaveKey, enabled = keyField.text.isNotBlank()) {
            Text(stringResource(Res.string.settings_key_save))
        }
    }
}

@Composable
private fun KeyField(
    state: SettingsUiState,
    field: TextFieldState,
    actions: SettingsActions,
) {
    // Tells the ViewModel about edits, one way only: it never writes back while the user types.
    val onKeyEdited by rememberUpdatedState(actions.onKeyEdited)
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.drop(1).collect { onKeyEdited() }
    }
    // Whether the typed key is shown. Not saved either: it says nothing worth restoring.
    var revealed by remember { mutableStateOf(false) }
    OutlinedSecureTextField(
        state = field,
        label = { Text(stringResource(Res.string.settings_key_field)) },
        placeholder = { Text("uc_live_…") },
        isError = state.keyInputError != null,
        supportingText =
            state.keyInputError?.let { error ->
                {
                    Text(
                        when (error) {
                            KeyInputError.INVALID_FORMAT -> stringResource(Res.string.settings_key_invalid_format)
                            KeyInputError.SAVE_FAILED -> stringResource(Res.string.settings_key_save_failed)
                        },
                    )
                }
            },
        textObfuscationMode = if (revealed) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
        trailingIcon = {
            TextButton(onClick = { revealed = !revealed }) {
                Text(stringResource(if (revealed) Res.string.settings_key_hide else Res.string.settings_key_show))
            }
        },
        keyboardOptions =
            KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
        onKeyboardAction = { actions.onSaveKey() },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun KeyCheckMessage(check: KeyCheck) {
    val text =
        when (check) {
            KeyCheck.Idle -> {
                return
            }

            KeyCheck.Checking -> {
                stringResource(Res.string.settings_check_checking)
            }

            is KeyCheck.Done -> {
                when (val result = check.result) {
                    KeyCheckResult.Accepted -> {
                        stringResource(Res.string.settings_check_accepted)
                    }

                    KeyCheckResult.NoKey -> {
                        stringResource(Res.string.settings_check_no_key)
                    }

                    KeyCheckResult.Refused -> {
                        stringResource(Res.string.settings_check_refused)
                    }

                    KeyCheckResult.Unreachable -> {
                        stringResource(Res.string.settings_check_unreachable)
                    }

                    is KeyCheckResult.Busy -> {
                        result.retryAfterSeconds?.let {
                            pluralStringResource(Res.plurals.settings_check_busy, it.toInt(), it.toInt())
                        } ?: stringResource(Res.string.settings_check_busy_later)
                    }

                    is KeyCheckResult.Failed -> {
                        result.status?.let { stringResource(Res.string.settings_check_failed_status, it) }
                            ?: stringResource(Res.string.settings_check_failed)
                    }
                }
            }
        }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color =
            if (check is KeyCheck.Done && check.result != KeyCheckResult.Accepted) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun ServerSection(
    state: SettingsUiState,
    field: TextFieldState,
    actions: SettingsActions,
) {
    val onBaseUrlEdited by rememberUpdatedState(actions.onBaseUrlEdited)
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.drop(1).collect { onBaseUrlEdited() }
    }
    val hosts = state.cleartextHosts.joinToString(" or ")
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeading(stringResource(Res.string.settings_server_heading))
        OutlinedTextField(
            state = field,
            label = { Text(stringResource(Res.string.settings_server_field)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            enabled = state.baseUrl != null,
            isError = state.baseUrlError != null,
            supportingText = {
                Text(
                    when (state.baseUrlError) {
                        BaseUrlProblem.NOT_A_URL -> {
                            stringResource(Res.string.settings_server_not_a_url)
                        }

                        BaseUrlProblem.CLEARTEXT_NOT_ALLOWED -> {
                            if (hosts.isEmpty()) {
                                stringResource(Res.string.settings_server_https_only)
                            } else {
                                stringResource(Res.string.settings_server_cleartext_hosts, hosts)
                            }
                        }

                        null -> {
                            if (hosts.isEmpty()) {
                                stringResource(Res.string.settings_server_https_only)
                            } else {
                                stringResource(Res.string.settings_server_debug_hint, hosts)
                            }
                        }
                    },
                )
            },
            keyboardOptions =
                KeyboardOptions(
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                ),
            onKeyboardAction = { actions.onSaveBaseUrl() },
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = actions.onSaveBaseUrl,
                enabled = state.baseUrl != null && field.text.toString() != state.baseUrl,
            ) {
                Text(stringResource(Res.string.settings_server_save))
            }
            TextButton(onClick = actions.onResetBaseUrl, enabled = !state.baseUrlIsDefault) {
                Text(stringResource(Res.string.settings_server_reset))
            }
        }
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
}
