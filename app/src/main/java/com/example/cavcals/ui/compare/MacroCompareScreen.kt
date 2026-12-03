package com.example.cavcals.ui.compare

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cavcals.R
import com.example.cavcals.analyze.Macros
import com.example.cavcals.data.EnergyUnit
import com.example.cavcals.data.PublicUser
import com.example.cavcals.data.SavedMeal
import com.example.cavcals.data.Units
import com.example.cavcals.ui.common.DaySelector
import com.example.cavcals.ui.common.LocalUserPreferences
import com.example.cavcals.ui.friends.displayName
import com.example.cavcals.ui.profile.MealCard
import com.example.cavcals.ui.theme.CavCalsTheme
import java.util.Date
import kotlin.math.roundToInt

/** Macro tab: connects [MacroCompareContent] to [MacroCompareViewModel]. */
@Composable
fun MacroCompareScreen(
    modifier: Modifier = Modifier,
    viewModel: MacroCompareViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MacroCompareContent(
        state = state,
        onDayChange = viewModel::onDayChange,
        onFriendToggle = viewModel::onFriendToggle,
        modifier = modifier,
    )
}

@Composable
fun MacroCompareContent(
    state: MacroCompareUiState,
    onDayChange: (Date) -> Unit,
    onFriendToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text(stringResource(R.string.compare_title), style = MaterialTheme.typography.headlineMedium) }

        item { DaySelector(day = state.day, onDayChange = onDayChange) }

        item { FriendPicker(state, onFriendToggle) }

        item { ComparisonTable(state.people) }

        state.people.forEach { person ->
            val key = person.user?.uid ?: "me"
            item(key = "title_$key") {
                Text(
                    if (person.isMe) stringResource(R.string.compare_your_meals)
                    else stringResource(R.string.compare_meals_of, displayName(person.user!!)),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            when {
                person.isLoading -> item(key = "loading_$key") { Text(stringResource(R.string.compare_loading)) }
                person.loadFailed -> item(key = "failed_$key") {
                    Text(stringResource(R.string.compare_load_failed), color = MaterialTheme.colorScheme.error)
                }
                person.meals.isEmpty() -> item(key = "empty_$key") { Text(stringResource(R.string.compare_no_meals)) }
                else -> items(person.meals, key = { "meal_${key}_${it.id}" }) { MealCard(it) }
            }
        }
    }
}

@Composable
private fun FriendPicker(state: MacroCompareUiState, onFriendToggle: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.compare_pick_friends), style = MaterialTheme.typography.titleSmall)
        when {
            state.friendsLoading -> Text(stringResource(R.string.compare_loading))
            state.friendsLoadFailed ->
                Text(stringResource(R.string.compare_friends_load_failed), color = MaterialTheme.colorScheme.error)
            state.friends.isEmpty() -> Text(stringResource(R.string.compare_no_friends))
            else -> Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                state.friends.forEach { friend ->
                    FilterChip(
                        selected = friend.uid in state.selectedIds,
                        onClick = { onFriendToggle(friend.uid) },
                        label = { Text(displayName(friend)) },
                    )
                }
            }
        }
    }
}

/**
 * Rows are calories, protein, carbs and fat; columns are you and each picked friend. Scrolls
 * sideways when more friends are picked than fit on the screen.
 */
@Composable
private fun ComparisonTable(people: List<PersonDay>) {
    val labelWidth = 72.dp
    val columnWidth = 88.dp
    // Label, how to read the number, and the unit format for each row. Energy follows the
    // kcal/kJ setting; macros are always grams.
    val energyUnit = LocalUserPreferences.current.energyUnit
    val rows = listOf(
        when (energyUnit) {
            EnergyUnit.Kcal -> MacroRow(R.string.compare_calories, R.string.compare_kcal) { it.calories }
            EnergyUnit.Kilojoules -> MacroRow(R.string.compare_calories, R.string.compare_kj) {
                Units.energy(it.calories, EnergyUnit.Kilojoules).toDouble()
            }
        },
        MacroRow(R.string.compare_protein, R.string.compare_grams) { it.protein },
        MacroRow(R.string.compare_carbs, R.string.compare_grams) { it.carbs },
        MacroRow(R.string.compare_fat, R.string.compare_grams) { it.fat },
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row {
                Text("", modifier = Modifier.width(labelWidth))
                people.forEach { person ->
                    Text(
                        if (person.isMe) stringResource(R.string.compare_you) else displayName(person.user!!),
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(columnWidth),
                    )
                }
            }
            HorizontalDivider()
            rows.forEach { row ->
                Row {
                    Text(stringResource(row.label), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(labelWidth))
                    people.forEach { person ->
                        Text(
                            when {
                                person.isLoading -> "…"
                                person.loadFailed -> "–"
                                else -> stringResource(row.unit, row.value(person.totals).roundToInt())
                            },
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(columnWidth),
                        )
                    }
                }
            }
        }
    }
}

private class MacroRow(@param:StringRes val label: Int, @param:StringRes val unit: Int, val value: (Macros) -> Double)

@Preview(showBackground = true)
@Composable
private fun MacroComparePreview() {
    val friend = PublicUser("f1", "jamie")
    val meal = SavedMeal("m1", "Lunch", Date(), listOf("Chicken", "Rice"), Macros(650.0, 45.0, 18.0, 70.0))
    CavCalsTheme {
        MacroCompareContent(
            state = MacroCompareUiState(
                friends = listOf(friend, PublicUser("f2", "sam_lifts")),
                friendsLoading = false,
                selectedIds = setOf("f1"),
                people = listOf(
                    PersonDay(null, listOf(meal), isLoading = false),
                    PersonDay(friend, emptyList(), isLoading = false),
                ),
            ),
            onDayChange = {},
            onFriendToggle = {},
        )
    }
}
