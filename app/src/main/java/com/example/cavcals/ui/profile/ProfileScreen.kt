package com.example.cavcals.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.NoMeals
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cavcals.R
import com.example.cavcals.ui.common.LocalBottomBarInset
import com.example.cavcals.analyze.Macros
import com.example.cavcals.data.EnergyUnit
import com.example.cavcals.data.MacroGoals
import com.example.cavcals.data.SavedMeal
import com.example.cavcals.ui.common.DaySelector
import com.example.cavcals.ui.common.LocalUserPreferences
import com.example.cavcals.ui.components.Banner
import com.example.cavcals.ui.components.BannerTone
import com.example.cavcals.ui.components.CalorieRing
import com.example.cavcals.ui.components.CavCard
import com.example.cavcals.ui.components.EmptyState
import com.example.cavcals.ui.components.HeroCard
import com.example.cavcals.ui.components.LoadingCards
import com.example.cavcals.ui.components.MacroChipRow
import com.example.cavcals.ui.components.MacroProgressRow
import com.example.cavcals.ui.components.ScreenHeader
import com.example.cavcals.ui.components.SectionHeader
import com.example.cavcals.ui.theme.UvaCyan
import com.example.cavcals.ui.theme.UvaMagenta
import com.example.cavcals.ui.theme.cav
import java.text.DateFormat
import kotlin.math.roundToInt

/**
 * Calendar tab (the "Profile" screen in the design): pick a day, see that day's totals against
 * the goals from Settings, and the meals saved on it.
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp + LocalBottomBarInset.current),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            ScreenHeader(
                title = stringResource(R.string.profile_title),
                subtitle = state.email?.let { stringResource(R.string.analyze_macros_signed_in_as, it) },
            )
        }

        item { DaySelector(day = state.day, onDayChange = viewModel::onDayChange) }

        item { DayHeroCard(state.dayTotals, preferences.goals, preferences.energyUnit) }

        if (preferences.goals == null) {
            item {
                Banner(
                    text = stringResource(R.string.profile_goals_none),
                    icon = Icons.Rounded.Flag,
                    tone = BannerTone.Warning,
                )
            }
        }

        item { SectionHeader(stringResource(R.string.profile_meals_section), count = state.meals.size) }

        when {
            state.isLoading -> item { LoadingCards() }
            state.loadFailed -> item {
                Banner(text = stringResource(R.string.profile_load_failed), icon = Icons.Rounded.CloudOff)
            }
            state.meals.isEmpty() -> item {
                EmptyState(
                    icon = Icons.Rounded.NoMeals,
                    title = stringResource(R.string.profile_no_meals),
                    body = stringResource(R.string.profile_no_meals_body),
                )
            }
            else -> items(state.meals, key = { it.id }) { meal -> MealCard(meal) }
        }
    }
}

/** Navy card: calorie ring on the left, protein / carbs / fat progress on the right. */
@Composable
private fun DayHeroCard(totals: Macros, goals: MacroGoals?, energyUnit: EnergyUnit) {
    val cav = MaterialTheme.cav
    HeroCard {
        Text(
            stringResource(R.string.profile_day_totals),
            style = MaterialTheme.typography.titleMedium,
            color = cav.onHero,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            CalorieRing(
                totals = totals,
                energyUnit = energyUnit,
                goalCalories = goals?.calories,
                size = 140.dp,
                strokeWidth = 15.dp,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MacroProgressRow(
                    label = stringResource(R.string.profile_goal_protein),
                    eaten = totals.protein.roundToInt(),
                    goal = goals?.protein,
                    unit = "g",
                    color = cav.protein,
                    textColor = cav.onHero,
                    mutedColor = cav.onHeroMuted,
                )
                MacroProgressRow(
                    label = stringResource(R.string.profile_goal_carbs),
                    eaten = totals.carbs.roundToInt(),
                    goal = goals?.carbs,
                    unit = "g",
                    color = cav.carbs,
                    textColor = cav.onHero,
                    mutedColor = cav.onHeroMuted,
                )
                MacroProgressRow(
                    label = stringResource(R.string.profile_goal_fat),
                    eaten = totals.fat.roundToInt(),
                    goal = goals?.fat,
                    unit = "g",
                    color = cav.fat,
                    textColor = cav.onHero,
                    mutedColor = cav.onHeroMuted,
                )
            }
        }
    }
}

/** One saved meal: an icon for the meal, its time, foods and macro chips. Also used by the Macro tab. */
@Composable
fun MealCard(meal: SavedMeal, modifier: Modifier = Modifier) {
    val (icon, tint) = mealIcon(meal.label)
    CavCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(meal.label, style = MaterialTheme.typography.titleMedium)
                if (meal.foodNames.isNotEmpty()) {
                    Text(
                        meal.foodNames.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
            }
            Text(
                DateFormat.getTimeInstance(DateFormat.SHORT).format(meal.eatenAt),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        MacroChipRow(meal.totals, LocalUserPreferences.current.energyUnit)
    }
}

/** Labels come from AnalyzeViewModel.labelForNow(); anything else gets the generic plate. */
@Composable
private fun mealIcon(label: String): Pair<ImageVector, Color> = when (label) {
    "Breakfast" -> Icons.Rounded.WbSunny to MaterialTheme.cav.calories
    "Lunch" -> Icons.Rounded.LunchDining to UvaCyan
    "Dinner" -> Icons.Rounded.Bedtime to UvaMagenta
    "Snack" -> Icons.Rounded.Cookie to MaterialTheme.cav.carbs
    else -> Icons.Rounded.LunchDining to MaterialTheme.colorScheme.primary
}
