package com.example.cavcals.ui.settings

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cavcals.R
import com.example.cavcals.data.ThemePreference
import com.example.cavcals.ui.theme.CavCalsTheme

/** Settings tab: connects [SettingsContent] to [SettingsViewModel]. */
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsContent(
        state = state,
        onUsernameInputChange = viewModel::onUsernameInputChange,
        onSaveUsernameClick = viewModel::onSaveUsernameClick,
        onDarkModeChange = viewModel::onDarkModeChange,
        onUseSystemThemeClick = viewModel::onUseSystemThemeClick,
        modifier = modifier,
    )
}

@Composable
fun SettingsContent(
    state: SettingsUiState,
    onUsernameInputChange: (String) -> Unit,
    onSaveUsernameClick: () -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onUseSystemThemeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column {
            Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium)
            state.email?.let {
                Text(stringResource(R.string.analyze_macros_signed_in_as, it), style = MaterialTheme.typography.bodySmall)
            }
        }

        if (state.profileLoadFailed) {
            Text(stringResource(R.string.settings_load_failed), color = MaterialTheme.colorScheme.error)
        }

        UsernameCard(state, onUsernameInputChange, onSaveUsernameClick)
        AppearanceCard(state, onDarkModeChange, onUseSystemThemeClick)
    }
}

@Composable
private fun UsernameCard(
    state: SettingsUiState,
    onUsernameInputChange: (String) -> Unit,
    onSaveUsernameClick: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_username_section), style = MaterialTheme.typography.titleMedium)
            Text(
                text = when {
                    state.isProfileLoading -> stringResource(R.string.settings_loading)
                    state.username != null -> stringResource(R.string.settings_username_current, state.username)
                    else -> stringResource(R.string.settings_username_none)
                },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )

            OutlinedTextField(
                value = state.usernameInput,
                onValueChange = onUsernameInputChange,
                label = {
                    Text(
                        stringResource(
                            if (state.username == null) R.string.settings_username_label_new
                            else R.string.settings_username_label_change
                        )
                    )
                },
                isError = state.usernameError != null,
                supportingText = {
                    Text(stringResource(state.usernameError ?: R.string.settings_username_hint))
                },
                singleLine = true,
                enabled = !state.isSavingUsername && !state.isProfileLoading,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onSaveUsernameClick() }),
                modifier = Modifier.fillMaxWidth(),
            )

            if (state.usernameSaved) {
                Text(
                    stringResource(R.string.settings_username_saved),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }

            Button(
                onClick = onSaveUsernameClick,
                enabled = !state.isSavingUsername && !state.isProfileLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                if (state.isSavingUsername) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Text(stringResource(R.string.settings_username_save))
                }
            }
        }
    }
}

@Composable
private fun AppearanceCard(
    state: SettingsUiState,
    onDarkModeChange: (Boolean) -> Unit,
    onUseSystemThemeClick: () -> Unit,
) {
    // With no saved choice the switch shows what the phone is doing right now.
    val isDark = when (state.theme) {
        ThemePreference.Dark -> true
        ThemePreference.Light -> false
        ThemePreference.System -> isSystemInDarkTheme()
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_appearance_section), style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_dark_mode), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(
                            if (state.theme == ThemePreference.System) R.string.settings_theme_following_system
                            else R.string.settings_theme_saved
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(
                    checked = isDark,
                    onCheckedChange = onDarkModeChange,
                    enabled = !state.isProfileLoading,
                )
            }
            if (state.theme != ThemePreference.System) {
                TextButton(onClick = onUseSystemThemeClick) {
                    Text(stringResource(R.string.settings_theme_use_system))
                }
            }
            state.themeError?.let {
                Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsPreview() {
    CavCalsTheme {
        SettingsContent(
            state = SettingsUiState(
                email = "student@example.com",
                username = "Cav_Fan",
                isProfileLoading = false,
                theme = ThemePreference.Dark,
                usernameInput = "taken.name",
                usernameError = R.string.settings_username_error_taken,
            ),
            onUsernameInputChange = {},
            onSaveUsernameClick = {},
            onDarkModeChange = {},
            onUseSystemThemeClick = {},
        )
    }
}
