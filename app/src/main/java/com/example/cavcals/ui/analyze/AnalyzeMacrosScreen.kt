package com.example.cavcals.ui.analyze

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NoPhotography
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cavcals.R
import com.example.cavcals.ui.common.LocalBottomBarInset
import com.example.cavcals.analyze.Macros
import com.example.cavcals.analyze.MealItem
import com.example.cavcals.data.EnergyUnit
import com.example.cavcals.data.Units
import com.example.cavcals.data.WeightUnit
import com.example.cavcals.ui.common.LocalUserPreferences
import com.example.cavcals.ui.components.Banner
import com.example.cavcals.ui.components.BannerTone
import com.example.cavcals.ui.components.CalorieRing
import com.example.cavcals.ui.components.CavCard
import com.example.cavcals.ui.components.Dot
import com.example.cavcals.ui.components.HeroCard
import com.example.cavcals.ui.components.MacroChipRow
import com.example.cavcals.ui.components.PillButton
import com.example.cavcals.ui.components.ScreenHeader
import com.example.cavcals.ui.components.SectionHeader
import com.example.cavcals.ui.components.SuccessBurst
import com.example.cavcals.ui.theme.cav
import kotlin.math.roundToInt

/**
 * Scan tab (the raised button in the bottom bar): take or choose a meal photo, see what was
 * found, fix portions, and save.
 *
 * The screen only renders [AnalyzeUiState] and forwards taps to [AnalyzeViewModel].
 */
@Composable
fun AnalyzeMacrosScreen(
    modifier: Modifier = Modifier,
    viewModel: AnalyzeViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    // Whether the in-app CameraX screen is open. rememberSaveable keeps it open across rotation.
    var showCamera by rememberSaveable { mutableStateOf(false) }
    var cameraDenied by rememberSaveable { mutableStateOf(false) }
    // Android asks the user once; after that the answer is remembered by the system.
    val requestCameraPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        cameraDenied = !granted
        showCamera = granted
    }
    // The system photo picker needs no storage permission. It's also the easiest way to demo
    // on the emulator: drag a food photo onto the emulator window, then choose it here.
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.onPhotoSelected(uri)
    }

    // A little buzz when the meal is saved, to go with the confetti.
    LaunchedEffect(state.isSaved) {
        if (state.isSaved) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
    }

    if (showCamera) {
        CameraCaptureScreen(
            onPhotoTaken = { uri ->
                showCamera = false
                viewModel.onPhotoSelected(uri)
            },
            onCancel = { showCamera = false },
            modifier = modifier,
        )
        return
    }

    val onTakePhoto = {
        val hasPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            cameraDenied = false
            showCamera = true
        } else {
            requestCameraPermission.launch(Manifest.permission.CAMERA)
        }
    }
    val onChoosePhoto = {
        pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp + LocalBottomBarInset.current),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            ScreenHeader(
                title = stringResource(R.string.analyze_macros_title),
                subtitle = stringResource(R.string.analyze_macros_subtitle),
            )
        }

        item {
            ScanHeroCard(
                state = state,
                onTakePhoto = onTakePhoto,
                onChoosePhoto = onChoosePhoto,
            )
        }

        if (cameraDenied) {
            item {
                Banner(
                    text = stringResource(R.string.camera_permission_denied),
                    icon = Icons.Rounded.NoPhotography,
                    tone = BannerTone.Info,
                )
            }
        }

        state.errorMessage?.let { message ->
            item { Banner(text = stringResource(message), icon = Icons.Rounded.ErrorOutline) }
        }

        val analysis = state.analysis
        if (analysis != null && analysis.items.isNotEmpty()) {
            item {
                Column {
                    SectionHeader(stringResource(R.string.analyze_found_title), count = analysis.items.size)
                    Text(
                        text = stringResource(R.string.analyze_found_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item { TotalsCard(analysis.totals) }
            itemsIndexed(analysis.items) { index, item ->
                FoodItemCard(
                    item = item,
                    portionInput = state.portionInputs.getOrElse(index) {
                        Units.formatPortion(item.grams, state.weightUnit)
                    },
                    weightUnit = state.weightUnit,
                    onPortionChange = { viewModel.onPortionChange(index, it) },
                )
            }
            item {
                SaveArea(
                    isSaving = state.isSaving,
                    isSaved = state.isSaved,
                    onSave = viewModel::onSaveClick,
                    onStartOver = viewModel::onStartOver,
                )
            }
        }
    }
}

/** Navy card holding the photo (or a camera prompt) and the two ways to get a photo. */
@Composable
private fun ScanHeroCard(
    state: AnalyzeUiState,
    onTakePhoto: () -> Unit,
    onChoosePhoto: () -> Unit,
) {
    val cav = MaterialTheme.cav
    HeroCard(contentPadding = 12.dp) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(MaterialTheme.shapes.large)
                .background(cav.onHero.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            val photo = state.photo
            if (photo != null) {
                Image(
                    bitmap = photo.asImageBitmap(),
                    contentDescription = stringResource(R.string.analyze_photo_description),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CameraPrompt()
            }
            // Fully qualified: inside HeroCard's Column the ColumnScope overload would be picked.
            androidx.compose.animation.AnimatedVisibility(state.isAnalyzing, enter = fadeIn(), exit = fadeOut()) {
                ScanningOverlay()
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        ) {
            PillButton(
                text = stringResource(R.string.analyze_take_photo),
                onClick = onTakePhoto,
                icon = Icons.Rounded.CameraAlt,
                enabled = !state.isAnalyzing,
                modifier = Modifier.weight(1.2f),
            )
            PillButton(
                text = stringResource(R.string.analyze_choose_photo),
                onClick = onChoosePhoto,
                icon = Icons.Rounded.PhotoLibrary,
                enabled = !state.isAnalyzing,
                containerColor = cav.onHero.copy(alpha = 0.16f),
                contentColor = cav.onHero,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Pulsing camera bubble shown before a photo is picked. */
@Composable
private fun CameraPrompt() {
    val cav = MaterialTheme.cav
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseScale",
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(24.dp),
    ) {
        Box(
            Modifier
                .scale(pulse)
                .size(84.dp)
                .clip(CircleShape)
                .background(cav.scanGradient),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
        }
        Text(
            text = stringResource(R.string.analyze_photo_placeholder),
            style = MaterialTheme.typography.bodyLarge,
            color = cav.onHero,
            textAlign = TextAlign.Center,
        )
    }
}

/** Dimmed photo with an orange scan line sweeping up and down, plus an "Analyzing" pill. */
@Composable
private fun ScanningOverlay() {
    val cav = MaterialTheme.cav
    val sweep by rememberInfiniteTransition(label = "scan").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "scanLine",
    )
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f)),
    ) {
        val lineHeight = 70.dp
        Box(
            Modifier
                .fillMaxWidth()
                .height(lineHeight)
                .offset(y = (maxHeight - lineHeight) * sweep)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, cav.calories.copy(alpha = 0.55f), Color.Transparent),
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.6f))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = cav.calories)
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.analyze_in_progress), style = MaterialTheme.typography.labelLarge, color = Color.White)
        }
    }
}

@Composable
private fun TotalsCard(totals: Macros) {
    val energyUnit = LocalUserPreferences.current.energyUnit
    val cav = MaterialTheme.cav
    CavCard {
        Text(stringResource(R.string.analyze_totals_title), style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            CalorieRing(
                totals = totals,
                energyUnit = energyUnit,
                size = 132.dp,
                strokeWidth = 14.dp,
                contentColor = MaterialTheme.colorScheme.onSurface,
                mutedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                MacroLegend(stringResource(R.string.compare_protein), totals.protein, cav.protein)
                MacroLegend(stringResource(R.string.compare_carbs), totals.carbs, cav.carbs)
                MacroLegend(stringResource(R.string.compare_fat), totals.fat, cav.fat)
            }
        }
    }
}

@Composable
private fun MacroLegend(label: String, grams: Double, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Dot(color, size = 12.dp)
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text("${grams.roundToInt()} g", style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun FoodItemCard(
    item: MealItem,
    portionInput: String,
    weightUnit: WeightUnit,
    onPortionChange: (String) -> Unit,
) {
    val energyUnit = LocalUserPreferences.current.energyUnit
    // Low-confidence guesses get a warning pill so the user knows to double-check them.
    val lowConfidence = item.confidence == "low"
    CavCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium)
                item.usdaName?.let {
                    Text(
                        text = stringResource(R.string.analyze_matched_as, it),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            OutlinedTextField(
                value = portionInput,
                onValueChange = onPortionChange,
                label = {
                    Text(
                        stringResource(
                            when (weightUnit) {
                                WeightUnit.Grams -> R.string.analyze_grams_label
                                WeightUnit.Ounces -> R.string.analyze_ounces_label
                            },
                        ),
                    )
                },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                textStyle = MaterialTheme.typography.titleMedium,
                keyboardOptions = KeyboardOptions(
                    keyboardType = when (weightUnit) {
                        WeightUnit.Grams -> KeyboardType.Number
                        WeightUnit.Ounces -> KeyboardType.Decimal
                    },
                ),
                modifier = Modifier.width(100.dp),
            )
        }
        if (lowConfidence) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    stringResource(R.string.analyze_low_confidence),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        val macros = item.macros
        if (macros != null) {
            MacroChipRow(macros, energyUnit)
        } else {
            Text(
                stringResource(R.string.analyze_no_match),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Save button, then a confetti check mark once the meal is saved. */
@Composable
private fun SaveArea(isSaving: Boolean, isSaved: Boolean, onSave: () -> Unit, onStartOver: () -> Unit) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (isSaved) {
            SuccessBurst(Modifier.size(150.dp))
            Text(stringResource(R.string.analyze_saved), style = MaterialTheme.typography.headlineSmall)
        } else {
            PillButton(
                text = stringResource(R.string.analyze_save),
                onClick = onSave,
                icon = Icons.Rounded.Check,
                loading = isSaving,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        TextButton(onClick = onStartOver, enabled = !isSaving) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.analyze_start_over), style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Unit symbols aren't translated, so they live in code rather than strings.xml. */
fun energySymbol(unit: EnergyUnit): String = when (unit) {
    EnergyUnit.Kcal -> "kcal"
    EnergyUnit.Kilojoules -> "kJ"
}
