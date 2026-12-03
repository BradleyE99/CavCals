package com.example.cavcals.ui.compare

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.NoMeals
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cavcals.R
import com.example.cavcals.ui.common.LocalBottomBarInset
import com.example.cavcals.analyze.Macros
import com.example.cavcals.data.EnergyUnit
import com.example.cavcals.data.PublicUser
import com.example.cavcals.data.SavedMeal
import com.example.cavcals.data.Units
import com.example.cavcals.ui.common.DaySelector
import com.example.cavcals.ui.common.LocalUserPreferences
import com.example.cavcals.ui.components.Avatar
import com.example.cavcals.ui.components.Banner
import com.example.cavcals.ui.components.BannerTone
import com.example.cavcals.ui.components.CavCard
import com.example.cavcals.ui.components.Dot
import com.example.cavcals.ui.components.EmptyState
import com.example.cavcals.ui.components.LoadingCards
import com.example.cavcals.ui.components.RoundedBar
import com.example.cavcals.ui.components.ScreenHeader
import com.example.cavcals.ui.components.SectionHeader
import com.example.cavcals.ui.friends.displayName
import com.example.cavcals.ui.profile.MealCard
import com.example.cavcals.ui.theme.CavCalsTheme
import com.example.cavcals.ui.theme.cav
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
    val cav = MaterialTheme.cav
    val energyUnit = LocalUserPreferences.current.energyUnit
    val energyLabel = when (energyUnit) {
        EnergyUnit.Kcal -> R.string.compare_kcal
        EnergyUnit.Kilojoules -> R.string.compare_kj
    }
    // One card per row of the old table: label, color, unit format, and how to read the number.
    val showdowns = listOf(
        Showdown(R.string.compare_calories, cav.calories, energyLabel) { Units.energy(it.calories, energyUnit).toDouble() },
        Showdown(R.string.compare_protein, cav.protein, R.string.compare_grams) { it.protein },
        Showdown(R.string.compare_carbs, cav.carbs, R.string.compare_grams) { it.carbs },
        Showdown(R.string.compare_fat, cav.fat, R.string.compare_grams) { it.fat },
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp + LocalBottomBarInset.current),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            ScreenHeader(
                title = stringResource(R.string.compare_title),
                subtitle = stringResource(R.string.compare_subtitle),
            )
        }

        item { DaySelector(day = state.day, onDayChange = onDayChange) }

        item { FriendPicker(state, onFriendToggle) }

        items(showdowns, key = { "showdown_${it.label}" }) { ShowdownCard(it, state.people) }

        state.people.forEach { person ->
            val key = person.user?.uid ?: "me"
            item(key = "title_$key") {
                SectionHeader(
                    if (person.isMe) stringResource(R.string.compare_your_meals)
                    else stringResource(R.string.compare_meals_of, displayName(person.user!!)),
                    count = person.meals.size,
                )
            }
            when {
                person.isLoading -> item(key = "loading_$key") { LoadingCards(count = 1) }
                person.loadFailed -> item(key = "failed_$key") {
                    Banner(text = stringResource(R.string.compare_load_failed), icon = Icons.Rounded.CloudOff)
                }
                person.meals.isEmpty() -> item(key = "empty_$key") {
                    EmptyState(icon = Icons.Rounded.NoMeals, title = stringResource(R.string.compare_no_meals))
                }
                else -> items(person.meals, key = { "meal_${key}_${it.id}" }) { MealCard(it) }
            }
        }
    }
}

@Composable
private fun FriendPicker(state: MacroCompareUiState, onFriendToggle: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.compare_pick_friends), style = MaterialTheme.typography.titleMedium)
        when {
            state.friendsLoading -> LoadingCards(count = 1, height = 40.dp)
            state.friendsLoadFailed ->
                Banner(text = stringResource(R.string.compare_friends_load_failed), icon = Icons.Rounded.CloudOff)
            state.friends.isEmpty() ->
                Banner(text = stringResource(R.string.compare_no_friends), icon = Icons.Rounded.GroupAdd, tone = BannerTone.Info)
            else -> Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                state.friends.forEach { friend ->
                    val name = displayName(friend)
                    FilterChip(
                        selected = friend.uid in state.selectedIds,
                        onClick = { onFriendToggle(friend.uid) },
                        label = { Text(name, style = MaterialTheme.typography.labelLarge) },
                        leadingIcon = { Avatar(name, size = 24.dp) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
        }
    }
}

/**
 * One macro, one bar per person, scaled to whoever is highest. The leader gets a trophy when
 * more than one person is being compared.
 */
@Composable
private fun ShowdownCard(showdown: Showdown, people: List<PersonDay>) {
    val values = people.map { if (it.isLoading || it.loadFailed) null else showdown.value(it.totals) }
    val max = values.filterNotNull().maxOrNull() ?: 0.0
    val leader = if (people.size > 1 && max > 0) values.indexOf(max) else -1
    val you = stringResource(R.string.compare_you)

    CavCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Dot(showdown.color, size = 12.dp)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(showdown.label), style = MaterialTheme.typography.titleLarge)
        }
        people.forEachIndexed { i, person ->
            val name = if (person.isMe) you else displayName(person.user!!)
            val value = values[i]
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(name, size = 30.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(76.dp),
                )
                RoundedBar(
                    fraction = if (value != null && max > 0) (value / max).toFloat() else 0f,
                    color = showdown.color,
                    height = 14.dp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    when {
                        person.isLoading -> "…"
                        value == null -> "–"
                        else -> stringResource(showdown.unit, value.roundToInt())
                    },
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(76.dp),
                )
                Icon(
                    Icons.Rounded.EmojiEvents,
                    contentDescription = if (i == leader) stringResource(R.string.compare_leader) else null,
                    tint = if (i == leader) MaterialTheme.cav.calories else Color.Transparent,
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(20.dp),
                )
            }
        }
    }
}

private class Showdown(
    @param:StringRes val label: Int,
    val color: Color,
    @param:StringRes val unit: Int,
    val value: (Macros) -> Double,
)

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
