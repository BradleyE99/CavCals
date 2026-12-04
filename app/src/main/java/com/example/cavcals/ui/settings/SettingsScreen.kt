package com.example.cavcals.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cavcals.R
import com.example.cavcals.ui.common.LocalBottomBarInset
import com.example.cavcals.data.EnergyUnit
import com.example.cavcals.data.ThemePreference
import com.example.cavcals.data.WeightUnit
import com.example.cavcals.ui.components.Avatar
import com.example.cavcals.ui.components.Banner
import com.example.cavcals.ui.components.CavCard
import com.example.cavcals.ui.components.HeroCard
import com.example.cavcals.ui.components.PillButton
import com.example.cavcals.ui.components.ScreenHeader
import com.example.cavcals.ui.theme.CavCalsTheme
import com.example.cavcals.ui.theme.cav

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
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp + LocalBottomBarInset.current),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenHeader(title = stringResource(R.string.settings_title))

        ProfileHero(state)

        if (state.profileLoadFailed) {
            Banner(text = stringResource(R.string.settings_load_failed), icon = Icons.Rounded.CloudOff)
        }

        UsernameCard(state, onUsernameInputChange, onSaveUsernameClick)
        AppearanceCard(state, onDarkModeChange, onUseSystemThemeClick)
        UnitsCard(state, onWeightUnitChange, onEnergyUnitChange)
        GoalsCard(state, onGoalInputsChange, onSaveGoalsClick, onClearGoalsClick)

        PillButton(
            text = stringResource(R.string.settings_sign_out),
            onClick = onSignOutClick,
            icon = Icons.AutoMirrored.Rounded.Logout,
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Navy card with a big avatar, the username and the signed-in email. */
@Composable
private fun ProfileHero(state: SettingsUiState) {
    val cav = MaterialTheme.cav
    val name = state.username ?: state.email ?: "?"
    HeroCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(
                name,
                size = 64.dp,
                // A light ring so the avatar stands out even when its color is close to the navy card.
                modifier = Modifier.border(3.dp, cav.onHero.copy(alpha = 0.35f), CircleShape),
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        state.isProfileLoading -> stringResource(R.string.settings_loading)
                        state.username != null -> "@${state.username}"
                        else -> stringResource(R.string.settings_username_none)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = cav.onHero,
                )
                state.email?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = cav.onHeroMuted, maxLines = 1)
                }
            }
        }
    }
}

/** A settings card with an icon bubble and title on top. */
@Composable
private fun SettingsSection(icon: ImageVector, title: String, content: @Composable ColumnScope.() -> Unit) {
    CavCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.titleLarge)
        }
        content()
    }
}

@Composable
private fun SavedNote(text: String) {
    Text(
        text,
        color = MaterialTheme.cav.success,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun UsernameCard(
    state: SettingsUiState,
    onUsernameInputChange: (String) -> Unit,
    onSaveUsernameClick: () -> Unit,
) {
    SettingsSection(Icons.Rounded.AlternateEmail, stringResource(R.string.settings_username_section)) {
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
            leadingIcon = { Text("@", style = MaterialTheme.typography.titleMedium) },
            isError = state.usernameError != null,
            supportingText = {
                Text(stringResource(state.usernameError ?: R.string.settings_username_hint))
            },
            singleLine = true,
            enabled = !state.isSavingUsername && !state.isProfileLoading,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onSaveUsernameClick() }),
            modifier = Modifier.fillMaxWidth(),
        )

        if (state.usernameSaved) SavedNote(stringResource(R.string.settings_username_saved))

        PillButton(
            text = stringResource(R.string.settings_username_save),
            onClick = onSaveUsernameClick,
            enabled = !state.isProfileLoading,
            loading = state.isSavingUsername,
            modifier = Modifier.fillMaxWidth(),
        )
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
    SettingsSection(Icons.Rounded.DarkMode, stringResource(R.string.settings_appearance_section)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.settings_dark_mode), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(
                        if (state.theme == ThemePreference.System) R.string.settings_theme_following_system
                        else R.string.settings_theme_saved
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = isDark, onCheckedChange = onDarkModeChange)
        }
        if (state.theme != ThemePreference.System) {
            TextButton(onClick = onUseSystemThemeClick) {
                Text(stringResource(R.string.settings_theme_use_system), style = MaterialTheme.typography.labelLarge)
            }
        }
        state.themeError?.let {
            Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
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
    SettingsSection(Icons.Rounded.Straighten, stringResource(R.string.settings_units_section)) {
        Text(stringResource(R.string.settings_units_portion), style = MaterialTheme.typography.titleSmall)
        SegmentedChoice(
            options = listOf(
                WeightUnit.Grams to stringResource(R.string.settings_units_grams),
                WeightUnit.Ounces to stringResource(R.string.settings_units_ounces),
            ),
            selected = state.weightUnit,
            onSelect = onWeightUnitChange,
        )
        Text(stringResource(R.string.settings_units_energy), style = MaterialTheme.typography.titleSmall)
        SegmentedChoice(
            options = listOf(
                EnergyUnit.Kcal to stringResource(R.string.settings_units_kcal),
                EnergyUnit.Kilojoules to stringResource(R.string.settings_units_kj),
            ),
            selected = state.energyUnit,
            onSelect = onEnergyUnitChange,
        )
        Text(
            stringResource(R.string.settings_units_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun <T> SegmentedChoice(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = value == selected,
                onClick = { onSelect(value) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                label = { Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1) },
            )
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
    val cav = MaterialTheme.cav
    SettingsSection(Icons.Rounded.Flag, stringResource(R.string.settings_goals_section)) {
        Text(
            stringResource(R.string.settings_goals_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        GoalField(
            value = inputs.calories,
            label = if (state.energyUnit == EnergyUnit.Kcal) R.string.settings_goals_calories_kcal
            else R.string.settings_goals_calories_kj,
            accent = cav.calories,
            onValueChange = { onGoalInputsChange(inputs.copy(calories = it)) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GoalField(
                value = inputs.protein,
                label = R.string.settings_goals_protein,
                accent = cav.protein,
                onValueChange = { onGoalInputsChange(inputs.copy(protein = it)) },
                modifier = Modifier.weight(1f),
            )
            GoalField(
                value = inputs.carbs,
                label = R.string.settings_goals_carbs,
                accent = cav.carbs,
                onValueChange = { onGoalInputsChange(inputs.copy(carbs = it)) },
                modifier = Modifier.weight(1f),
            )
            GoalField(
                value = inputs.fat,
                label = R.string.settings_goals_fat,
                accent = cav.fat,
                onValueChange = { onGoalInputsChange(inputs.copy(fat = it)) },
                modifier = Modifier.weight(1f),
            )
        }
        state.goalsError?.let {
            Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        if (state.goalsSaved) SavedNote(stringResource(R.string.settings_goals_saved))
        Row(verticalAlignment = Alignment.CenterVertically) {
            PillButton(
                text = stringResource(R.string.settings_goals_save),
                onClick = onSaveGoalsClick,
                modifier = Modifier.weight(1f),
            )
            if (state.hasSavedGoals) {
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = onClearGoalsClick) {
                    Text(stringResource(R.string.settings_goals_clear), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun GoalField(
    value: String,
    label: Int,
    accent: androidx.compose.ui.graphics.Color,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(label), maxLines = 1) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        textStyle = MaterialTheme.typography.titleMedium,
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            focusedBorderColor = accent,
            focusedLabelColor = MaterialTheme.colorScheme.onSurface,
            cursorColor = accent,
        ),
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
