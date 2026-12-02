package com.example.cavcals.data

import kotlin.math.roundToInt

/**
 * Unit conversions and the text rules for the portion field. Plain functions with no Android
 * code, so they are covered by unit tests.
 *
 * Everything is stored in grams and kcal; conversion only happens at the edges (what is shown,
 * what is typed). Analogy: a bank keeps your balance in one currency and only converts at the ATM.
 */
object Units {
    const val GRAMS_PER_OUNCE = 28.349523125
    const val KJ_PER_KCAL = 4.184

    /** kcal -> the number shown in [unit], rounded to a whole number. */
    fun energy(kcal: Double, unit: EnergyUnit): Int = when (unit) {
        EnergyUnit.Kcal -> kcal.roundToInt()
        EnergyUnit.Kilojoules -> (kcal * KJ_PER_KCAL).roundToInt()
    }

    /** A number typed in [unit] -> kcal for storage. */
    fun energyToKcal(value: Int, unit: EnergyUnit): Int = when (unit) {
        EnergyUnit.Kcal -> value
        EnergyUnit.Kilojoules -> (value / KJ_PER_KCAL).roundToInt()
    }

    /** grams -> portion text: "150" in grams, "5.3" in ounces (one decimal, no trailing ".0"). */
    fun formatPortion(grams: Int, unit: WeightUnit): String = when (unit) {
        WeightUnit.Grams -> grams.toString()
        WeightUnit.Ounces -> {
            val tenths = (grams * 10 / GRAMS_PER_OUNCE).roundToInt()
            if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
        }
    }

    /**
     * Keeps only what the portion field accepts: up to 5 digits for grams; for ounces up to
     * 3 digits, one ".", and one digit after it.
     */
    fun cleanPortionInput(text: String, unit: WeightUnit): String = when (unit) {
        WeightUnit.Grams -> text.filter(Char::isDigit).take(5)
        WeightUnit.Ounces -> {
            val kept = text.filter { it.isDigit() || it == '.' }
            val dot = kept.indexOf('.')
            if (dot < 0) {
                kept.take(3)
            } else {
                val whole = kept.substring(0, dot).take(3)
                val fraction = kept.substring(dot + 1).filter(Char::isDigit).take(1)
                "$whole.$fraction"
            }
        }
    }

    /** Portion text -> grams. Blank or "." counts as 0, so the totals show 0 while typing. */
    fun portionToGrams(text: String, unit: WeightUnit): Int = when (unit) {
        WeightUnit.Grams -> text.toIntOrNull() ?: 0
        WeightUnit.Ounces -> ((text.toDoubleOrNull() ?: 0.0) * GRAMS_PER_OUNCE).roundToInt()
    }
}
