package com.example.cavcals.ui.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cavcals.R
import com.example.cavcals.analyze.Macros
import com.example.cavcals.data.EnergyUnit
import com.example.cavcals.data.MacroGoals
import com.example.cavcals.data.Units
import com.example.cavcals.data.SavedMeal
import com.example.cavcals.ui.analyze.energySymbol
import com.example.cavcals.ui.analyze.macroLine
import com.example.cavcals.ui.common.DaySelector
import com.example.cavcals.ui.common.LocalUserPreferences
import java.text.DateFormat
import kotlin.math.roundToInt

/**
 * Calendar tab (the "Profile" screen in the design): pick a day, see that day's meals and totals.
 */
@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val preferences = LocalUserPreferences.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineMedium)
                state.email?.let {
                    Text(stringResource(R.string.analyze_macros_signed_in_as, it), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            DaySelector(day = state.day, onDayChange = viewModel::onDayChange)
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(stringResource(R.string.profile_day_totals), style = MaterialTheme.typography.titleSmall)
                    Text(macroLine(state.dayTotals, preferences.energyUnit), fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item { GoalsCard(state.dayTotals, preferences.goals, preferences.energyUnit) }

        when {
            state.isLoading -> item { Text(stringResource(R.string.profile_loading)) }
            state.loadFailed -> item {
                Text(stringResource(R.string.profile_load_failed), color = MaterialTheme.colorScheme.error)
            }
            state.meals.isEmpty() -> item { Text(stringResource(R.string.profile_no_meals)) }
            else -> items(state.meals, key = { it.id }) { meal -> MealCard(meal) }
        }

        item {
            TextButton(onClick = viewModel::onSignOut) { Text(stringResource(R.string.profile_sign_out)) }
        }
    }
}

/** One saved meal: label, time, foods and macros. Also used by the Macro tab for friends' meals. */
@Composable
fun MealCard(meal: SavedMeal, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row {
                Text(meal.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text(
                    DateFormat.getTimeInstance(DateFormat.SHORT).format(meal.eatenAt),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (meal.foodNames.isNotEmpty()) {
                Text(meal.foodNames.joinToString(", "), style = MaterialTheme.typography.bodySmall)
            }
            Text(macroLine(meal.totals, LocalUserPreferences.current.energyUnit), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** The day's totals against the daily goals saved in Settings (DataStore). */
@Composable
private fun GoalsCard(totals: Macros, goals: MacroGoals?, energyUnit: EnergyUnit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.profile_goals_title), style = MaterialTheme.typography.titleSmall)
            if (goals == null) {
                Text(stringResource(R.string.profile_goals_none), style = MaterialTheme.typography.bodySmall)
            } else {
                GoalRow(
                    R.string.profile_goal_calories,
                    eaten = Units.energy(totals.calories, energyUnit),
                    goal = Units.energy(goals.calories.toDouble(), energyUnit),
                    unit = energySymbol(energyUnit),
                )
                GoalRow(R.string.profile_goal_protein, totals.protein.roundToInt(), goals.protein, "g")
                GoalRow(R.string.profile_goal_carbs, totals.carbs.roundToInt(), goals.carbs, "g")
                GoalRow(R.string.profile_goal_fat, totals.fat.roundToInt(), goals.fat, "g")
            }
        }
    }
}

@Composable
private fun GoalRow(@StringRes label: Int, eaten: Int, goal: Int, unit: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                stringResource(R.string.profile_goal_progress, eaten, goal, unit),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        // Capped at full; going over the goal just shows a full bar.
        LinearProgressIndicator(
            progress = { if (goal > 0) (eaten.toFloat() / goal).coerceIn(0f, 1f) else 0f },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
