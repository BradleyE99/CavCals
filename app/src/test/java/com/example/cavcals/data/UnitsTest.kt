package com.example.cavcals.data

import org.junit.Assert.assertEquals
import org.junit.Test

class UnitsTest {

    @Test
    fun energyConvertsKcalToKilojoules() {
        assertEquals(250, Units.energy(250.0, EnergyUnit.Kcal))
        assertEquals(1046, Units.energy(250.0, EnergyUnit.Kilojoules))
        assertEquals(2000, Units.energyToKcal(8368, EnergyUnit.Kilojoules))
        assertEquals(2000, Units.energyToKcal(2000, EnergyUnit.Kcal))
    }

    @Test
    fun portionsFormatInTheChosenUnit() {
        assertEquals("150", Units.formatPortion(150, WeightUnit.Grams))
        assertEquals("5.3", Units.formatPortion(150, WeightUnit.Ounces))
        // A whole number of ounces drops the ".0".
        assertEquals("4", Units.formatPortion(113, WeightUnit.Ounces))
        assertEquals("0", Units.formatPortion(0, WeightUnit.Ounces))
    }

    @Test
    fun portionInputKeepsOnlyAValidNumberShape() {
        assertEquals("12345", Units.cleanPortionInput("12a345678", WeightUnit.Grams))
        assertEquals("12", Units.cleanPortionInput("1.2", WeightUnit.Grams))
        assertEquals("5.3", Units.cleanPortionInput("5.37", WeightUnit.Ounces))
        assertEquals("5.3", Units.cleanPortionInput("5.3.", WeightUnit.Ounces))
        assertEquals("12.", Units.cleanPortionInput("12.", WeightUnit.Ounces))
        assertEquals("123", Units.cleanPortionInput("12345", WeightUnit.Ounces))
        assertEquals("", Units.cleanPortionInput("", WeightUnit.Ounces))
    }

    @Test
    fun portionTextConvertsToGrams() {
        assertEquals(150, Units.portionToGrams("150", WeightUnit.Grams))
        assertEquals(0, Units.portionToGrams("", WeightUnit.Grams))
        assertEquals(113, Units.portionToGrams("4", WeightUnit.Ounces))
        assertEquals(14, Units.portionToGrams(".5", WeightUnit.Ounces))
        assertEquals(340, Units.portionToGrams("12.", WeightUnit.Ounces))
        assertEquals(0, Units.portionToGrams(".", WeightUnit.Ounces))
    }
}
