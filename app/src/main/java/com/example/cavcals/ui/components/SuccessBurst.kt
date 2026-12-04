package com.example.cavcals.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.cavcals.R

/**
 * Orange check mark that pops in with UVA-colored confetti, played once (res/raw/success_burst.json).
 */
@Composable
fun SuccessBurst(modifier: Modifier = Modifier) {
    val composition = rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.success_burst))
    val progress = animateLottieCompositionAsState(composition.value, iterations = 1)
    LottieAnimation(composition = composition.value, progress = { progress.value }, modifier = modifier)
}
