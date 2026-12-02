package com.example.cavcals.ui.settings

import com.example.cavcals.R
import com.example.cavcals.data.EnergyUnit
import com.example.cavcals.data.MacroGoals
import com.example.cavcals.ui.settings.SettingsViewModel.GoalsParse
import org.junit.Assert.assertEquals
import org.junit.Test

class GoalsParseTest {

    @Test
    fun validGoalsAreStoredInKcal() {
        assertEquals(
            GoalsParse.Valid(MacroGoals(2000, 150, 200, 60)),
            SettingsViewModel.parseGoals(GoalInputs("2000", "150", "200", "60"), EnergyUnit.Kcal),
        )
        assertEquals(
            GoalsParse.Valid(MacroGoals(2000, 150, 200, 60)),
            SettingsViewModel.parseGoals(GoalInputs("8368", "150", "200", "60"), EnergyUnit.Kilojoules),
        )
    }

    @Test
    fun missingOrOutOfRangeGoalsAreRejected() {
        assertEquals(
            GoalsParse.Invalid(R.string.settings_goals_error_missing),
            SettingsViewModel.parseGoals(GoalInputs("2000", "", "200", "60"), EnergyUnit.Kcal),
        )
        assertEquals(
            GoalsParse.Invalid(R.string.settings_goals_error_range),
            SettingsViewModel.parseGoals(GoalInputs("100", "150", "200", "60"), EnergyUnit.Kcal),
        )
        assertEquals(
            GoalsParse.Invalid(R.string.settings_goals_error_range),
            SettingsViewModel.parseGoals(GoalInputs("2000", "1500", "200", "60"), EnergyUnit.Kcal),
        )
    }
}
