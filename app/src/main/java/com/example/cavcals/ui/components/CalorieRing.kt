package com.example.cavcals.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cavcals.R
import com.example.cavcals.analyze.Macros
import com.example.cavcals.data.EnergyUnit
import com.example.cavcals.data.Units
import com.example.cavcals.ui.analyze.energySymbol
import com.example.cavcals.ui.theme.cav

/**
 * Ring split into protein, carbs and fat by how many calories each one supplies
 * (4 kcal/g, 4 kcal/g, 9 kcal/g). With a calorie goal, the ring fills as the day's total
 * approaches it; without one, a non-empty meal fills the whole ring.
 *
 * The big number in the middle counts up when it changes.
 */
@Composable
fun CalorieRing(
    totals: Macros,
    energyUnit: EnergyUnit,
    modifier: Modifier = Modifier,
    goalCalories: Int? = null,
    size: Dp = 168.dp,
    strokeWidth: Dp = 18.dp,
    contentColor: Color = MaterialTheme.cav.onHero,
    mutedColor: Color = MaterialTheme.cav.onHeroMuted,
    trackColor: Color = contentColor.copy(alpha = 0.14f),
) {
    val cav = MaterialTheme.cav
    val fill = when {
        totals.calories <= 0.0 -> 0f
        goalCalories != null && goalCalories > 0 -> (totals.calories / goalCalories).toFloat().coerceIn(0f, 1f)
        else -> 1f
    }
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(fill) { sweep.animateTo(fill, tween(900, easing = FastOutSlowInEasing)) }

    val parts = listOf(
        totals.protein * 4 to cav.protein,
        totals.carbs * 4 to cav.carbs,
        totals.fat * 9 to cav.fat,
    )
    val partsTotal = parts.sumOf { it.first }.takeIf { it > 0 } ?: 1.0

    val shown = Units.energy(totals.calories, energyUnit)
    val goalShown = goalCalories?.let { Units.energy(it.toDouble(), energyUnit) }
    val symbol = energySymbol(energyUnit)

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = if (goalShown != null) "$shown of $goalShown $symbol" else "$shown $symbol" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = Offset(inset, inset)
            drawArc(trackColor, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))

            val total = 360f * sweep.value
            if (total <= 0f) return@Canvas
            // Small gaps between segments; round caps would otherwise overlap and hide them.
            val gap = if (total > 30f) 6f else 0f
            var start = -90f
            parts.forEach { (cal, color) ->
                val segment = (cal / partsTotal).toFloat() * total
                if (segment <= 0.5f) return@forEach
                val drawn = (segment - gap).coerceAtLeast(0.5f)
                drawArc(color, start + gap / 2, drawn, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                start += segment
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                animatedInt(shown).toString(),
                style = MaterialTheme.typography.displaySmall,
                color = contentColor,
            )
            Text(
                if (goalShown != null) stringResource(R.string.ring_of_goal, goalShown, symbol) else symbol,
                style = MaterialTheme.typography.labelMedium,
                color = mutedColor,
            )
        }
    }
}
