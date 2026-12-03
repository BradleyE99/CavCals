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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cavcals.R
import com.example.cavcals.data.EnergyUnit
import com.example.cavcals.data.ThemePreference
import com.example.cavcals.data.WeightUnit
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
        onWeightUnitChange = viewModel::onWeightUnitChange,
        onEnergyUnitChange = viewModel::onEnergyUnitChange,
        onGoalInputsChange = viewModel::onGoalInputsChange,
        onSaveGoalsClick = viewModel::onSaveGoalsClick,
        onClearGoalsClick = viewModel::onClearGoalsClick,
        onSignOutClick = viewModel::onSignOut,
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
    onWeightUnitChange: (WeightUnit) -> Unit,
    onEnergyUnitChange: (EnergyUnit) -> Unit,
    onGoalInputsChange: (GoalInputs) -> Unit,
    onSaveGoalsClick: () -> Unit,
    onClearGoalsClick: () -> Unit,
    onSignOutClick: () -> Unit,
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
        UnitsCard(state, onWeightUnitChange, onEnergyUnitChange)
        GoalsCard(state, onGoalInputsChange, onSaveGoalsClick, onClearGoalsClick)

        OutlinedButton(
            onClick = onSignOutClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(stringResource(R.string.settings_sign_out))
        }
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
                Switch(checked = isDark, onCheckedChange = onDarkModeChange)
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

/** Grams/ounces for portions and kcal/kJ for energy, saved in DataStore. */
@Composable
private fun UnitsCard(
    state: SettingsUiState,
    onWeightUnitChange: (WeightUnit) -> Unit,
    onEnergyUnitChange: (EnergyUnit) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_units_section), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.settings_units_portion), style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.weightUnit == WeightUnit.Grams,
                    onClick = { onWeightUnitChange(WeightUnit.Grams) },
                    label = { Text(stringResource(R.string.settings_units_grams)) },
                )
                FilterChip(
                    selected = state.weightUnit == WeightUnit.Ounces,
                    onClick = { onWeightUnitChange(WeightUnit.Ounces) },
                    label = { Text(stringResource(R.string.settings_units_ounces)) },
                )
            }
            Text(stringResource(R.string.settings_units_energy), style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.energyUnit == EnergyUnit.Kcal,
                    onClick = { onEnergyUnitChange(EnergyUnit.Kcal) },
                    label = { Text(stringResource(R.string.settings_units_kcal)) },
                )
                FilterChip(
                    selected = state.energyUnit == EnergyUnit.Kilojoules,
                    onClick = { onEnergyUnitChange(EnergyUnit.Kilojoules) },
                    label = { Text(stringResource(R.string.settings_units_kj)) },
                )
            }
            Text(stringResource(R.string.settings_units_hint), style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Daily calorie and macro targets, saved in DataStore and shown on the Calendar tab. */
@Composable
private fun GoalsCard(
    state: SettingsUiState,
    onGoalInputsChange: (GoalInputs) -> Unit,
    onSaveGoalsClick: () -> Unit,
    onClearGoalsClick: () -> Unit,
) {
    val inputs = state.goalInputs
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_goals_section), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.settings_goals_hint), style = MaterialTheme.typography.bodySmall)
            GoalField(
                value = inputs.calories,
                label = if (state.energyUnit == EnergyUnit.Kcal) R.string.settings_goals_calories_kcal
                else R.string.settings_goals_calories_kj,
                onValueChange = { onGoalInputsChange(inputs.copy(calories = it)) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GoalField(
                    value = inputs.protein,
                    label = R.string.settings_goals_protein,
                    onValueChange = { onGoalInputsChange(inputs.copy(protein = it)) },
                    modifier = Modifier.weight(1f),
                )
                GoalField(
                    value = inputs.carbs,
                    label = R.string.settings_goals_carbs,
                    onValueChange = { onGoalInputsChange(inputs.copy(carbs = it)) },
                    modifier = Modifier.weight(1f),
                )
                GoalField(
                    value = inputs.fat,
                    label = R.string.settings_goals_fat,
                    onValueChange = { onGoalInputsChange(inputs.copy(fat = it)) },
                    modifier = Modifier.weight(1f),
                )
            }
            state.goalsError?.let {
                Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            if (state.goalsSaved) {
                Text(
                    stringResource(R.string.settings_goals_saved),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = onSaveGoalsClick) { Text(stringResource(R.string.settings_goals_save)) }
                if (state.hasSavedGoals) {
                    TextButton(onClick = onClearGoalsClick) { Text(stringResource(R.string.settings_goals_clear)) }
                }
            }
        }
    }
}

@Composable
private fun GoalField(
    value: String,
    label: Int,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(label), maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        modifier = modifier.fillMaxWidth(),
    )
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
            onWeightUnitChange = {},
            onEnergyUnitChange = {},
            onGoalInputsChange = {},
            onSaveGoalsClick = {},
            onClearGoalsClick = {},
            onSignOutClick = {},
        )
    }
}
