package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CompanionMood
import com.example.data.IntakeSource
import com.example.ui.character.CartoonCharacterAvatar
import com.example.ui.theme.HydroTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WavyHydrationProgressBar
import com.example.ui.theme.scallopedBadgeShape
import kotlin.math.roundToInt

/**
 * Focused Main Buddy Screen:
 * Makes the animated cartoon buddy HUGE and unmistakable, with only a compact Wardrobe button
 * and effortless water logging controls (logs live in Tab 2, customization & goals live in Setup).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    dashboard: HydrationDashboard,
    isMusicMuted: Boolean,
    onToggleMusicMuted: () -> Unit,
    onLogBottle: () -> Unit,
    onLogQuick: (Long, IntakeSource, String) -> Unit,
    onUpdateBottle: (Long, String) -> Unit,
    onTapBuddy: () -> Unit,
    onOpenWardrobe: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showBottleEditorSheet by remember { mutableStateOf(false) }
    var showCustomPourDialog by remember { mutableStateOf(false) }

    val profile = dashboard.profile
    val level = dashboard.buddyLevel
    val scrollState = rememberScrollState()

    val moodSpeech = when {
        dashboard.isCharacterCelebrating -> "Yum!! ${profile.companionName} loves those ${dashboard.characterTreat.title}s!"
        dashboard.companionMood == CompanionMood.THIRSTY -> "${profile.companionName} is thirsty — log water for a ${dashboard.characterTreat.title} shower!"
        dashboard.companionMood == CompanionMood.HAPPY -> "${profile.companionName} is happy & hydrated! Keep going!"
        else -> "${profile.companionName} is radiant! Daily goal complete!"
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Clean Minimal Header: Buddy Name, Streak Pill, and Compact Wardrobe Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.companionName,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Lv.${level.level} ${level.title}  •  ${profile.healthPoints} HP",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Current streak",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "${profile.currentStreak}d",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }

                    // Compact Minimize/Mute Music Toggle Button (48.dp touch target)
                    FilledTonalIconButton(
                        onClick = onToggleMusicMuted,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (isMusicMuted) {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            contentColor = if (isMusicMuted) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("toggle_music_mute_button")
                    ) {
                        Icon(
                            imageVector = if (isMusicMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = if (isMusicMuted) "Unmute goal celebration music" else "Mute goal celebration music",
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    // Compact Wardrobe Icon Button (48.dp touch target)
                    FilledTonalIconButton(
                        onClick = onOpenWardrobe,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_wardrobe_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Checkroom,
                            contentDescription = "Open ${profile.companionName}'s Wardrobe",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // MASSIVE Centerpiece Cartoon Buddy Stage
            Surface(
                shape = RoundedCornerShape(36.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 3.dp,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(330.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.80f),
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.48f),
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    )
                                )
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTapBuddy()
                            }
                            .testTag("buddy_hero_stage"),
                        contentAlignment = Alignment.Center
                    ) {
                        // Radiant soft halo directly behind the giant buddy
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f),
                            modifier = Modifier.size(258.dp)
                        ) {}

                        CartoonCharacterAvatar(
                            species = dashboard.characterSpecies,
                            palette = dashboard.characterColor,
                            mood = dashboard.companionMood,
                            equippedAccessory = profile.equippedAccessory,
                            favoriteTreat = dashboard.characterTreat,
                            isCelebrating = dashboard.isCharacterCelebrating,
                            size = 290.dp,
                            contentDescriptionText = "${profile.companionName} feeling ${dashboard.companionMood.title}"
                        )

                        // Minimal Mood Badge top-left
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.90f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = dashboard.companionMood.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Compact HP Badge top-right
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = "Health Points",
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${profile.healthPoints}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = moodSpeech,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(12.dp))

                    // Clean Daily Hydration Progress Readout
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            AnimatedContent(
                                targetState = dashboard.todayTotalMl,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "today_ml_anim"
                            ) { totalMl ->
                                Text(
                                    text = "$totalMl",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "/ ${profile.dailyGoalMl} ml",
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = if (dashboard.goalReachedToday) {
                                HydroTheme.extended.sageContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (dashboard.goalReachedToday) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = HydroTheme.extended.sage,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    text = "${(dashboard.progressFraction * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = if (dashboard.goalReachedToday) {
                                        HydroTheme.extended.onSageContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    WavyHydrationProgressBar(
                        progress = dashboard.progressFraction.coerceAtMost(1f),
                        activeColor = if (dashboard.goalReachedToday) {
                            HydroTheme.extended.sage
                        } else {
                            HydroTheme.extended.waterWave
                        },
                        contentDescriptionText = "Daily hydration progress ${(dashboard.progressFraction * 100).roundToInt()} percent"
                    )
                }
            }

            // Focused Drink Logging Controls
            val bottleInteraction = remember { MutableInteractionSource() }
            val bottlePressed by bottleInteraction.collectIsPressedAsState()
            val bottleScale by animateFloatAsState(
                targetValue = if (bottlePressed) 0.96f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "bottle_btn_scale"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLogBottle()
                    },
                    interactionSource = bottleInteraction,
                    shape = RoundedCornerShape(
                        topStart = 28.dp,
                        bottomStart = 28.dp,
                        topEnd = 14.dp,
                        bottomEnd = 14.dp
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(66.dp)
                        .scale(bottleScale)
                        .testTag("log_bottle_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cookie,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "Drink +${profile.bottleSizeMl} ml",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val sipPts = (profile.bottleSizeMl / 10L).coerceAtLeast(10L)
                        Text(
                            text = "${profile.bottleLabel} • +$sipPts HP & ${dashboard.characterTreat.title} rain!",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                            maxLines = 1
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = { showBottleEditorSheet = true },
                    shape = RoundedCornerShape(
                        topStart = 14.dp,
                        bottomStart = 14.dp,
                        topEnd = 28.dp,
                        bottomEnd = 28.dp
                    ),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .size(width = 62.dp, height = 66.dp)
                        .testTag("edit_bottle_size_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit water bottle size",
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Quick-pour expressive pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onLogQuick(250L, IntakeSource.QUICK, "Glass of Water")
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_250_button"),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text(
                        text = "+250 ml",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }
                FilledTonalButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onLogQuick(500L, IntakeSource.QUICK, "Half-Liter Pour")
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_500_button"),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text(
                        text = "+500 ml",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }
                OutlinedButton(
                    onClick = { showCustomPourDialog = true },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_custom_button"),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.today_custom_pour),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }

    if (showBottleEditorSheet) {
        BottleEditorBottomSheet(
            currentSizeMl = profile.bottleSizeMl.toInt(),
            currentLabel = profile.bottleLabel,
            onDismiss = { showBottleEditorSheet = false },
            onSave = { newSize, newLabel ->
                onUpdateBottle(newSize.toLong(), newLabel)
                showBottleEditorSheet = false
            }
        )
    }

    if (showCustomPourDialog) {
        CustomPourDialog(
            onDismiss = { showCustomPourDialog = false },
            onConfirm = { amount, note ->
                onLogQuick(amount.toLong(), IntakeSource.CUSTOM, note)
                showCustomPourDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BottleEditorBottomSheet(
    currentSizeMl: Int,
    currentLabel: String,
    onDismiss: () -> Unit,
    onSave: (Int, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var sliderValue by remember { mutableFloatStateOf(currentSizeMl.toFloat().coerceIn(200f, 2500f)) }
    var bottleLabel by remember { mutableStateOf(currentLabel) }
    val presets = listOf(500, 750, 800, 1000, 1200, 1500, 2000)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.bottle_sheet_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.bottle_sheet_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = bottleLabel,
                onValueChange = { if (it.length <= 40) bottleLabel = it },
                label = { Text(stringResource(R.string.bottle_name_label)) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bottle_label_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.bottle_size_label),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "${(sliderValue / 50f).roundToInt() * 50} ml",
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Slider(
                value = sliderValue,
                onValueChange = { sliderValue = it },
                valueRange = 200f..2500f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bottle_size_slider")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val roundedMl = (sliderValue / 50f).roundToInt() * 50
                presets.forEach { preset ->
                    val selected = roundedMl == preset
                    Surface(
                        onClick = { sliderValue = preset.toFloat() },
                        shape = CircleShape,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("bottle_preset_$preset")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = if (preset >= 1000 && preset % 1000 == 0) "${preset / 1000} L" else "$preset ml",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    val finalMl = ((sliderValue / 50f).roundToInt() * 50).coerceIn(100, 3000)
                    onSave(finalMl, bottleLabel.trim().ifBlank { "My Water Bottle" })
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_bottle_button")
            ) {
                Text(
                    text = stringResource(R.string.bottle_save),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun CustomPourDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int, String) -> Unit
) {
    var amountText by remember { mutableStateOf("350") }
    var noteText by remember { mutableStateOf("") }
    val parsed = amountText.toIntOrNull()
    val valid = parsed != null && parsed in 10..5000

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = stringResource(R.string.custom_pour_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.length <= 4 && input.all { it.isDigit() }) {
                            amountText = input
                        }
                    },
                    label = { Text(stringResource(R.string.custom_pour_hint)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_pour_amount_input")
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 40) noteText = it },
                    label = { Text(stringResource(R.string.custom_pour_note_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (valid && parsed != null) {
                        onConfirm(parsed, noteText.trim().ifBlank { "Custom Drink" })
                    }
                },
                enabled = valid,
                shape = CircleShape,
                modifier = Modifier.testTag("confirm_custom_pour_button")
            ) {
                Text(stringResource(R.string.action_log_water))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun GoalCelebrationDialog(
    event: GoalCelebrationEvent,
    isMusicMuted: Boolean,
    onToggleMusicMuted: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(32.dp),
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    FilledTonalIconButton(
                        onClick = onToggleMusicMuted,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(48.dp)
                            .testTag("dialog_mute_music_button")
                    ) {
                        Icon(
                            imageVector = if (isMusicMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = if (isMusicMuted) "Unmute celebration music" else "Mute celebration music",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Surface(
                        shape = scallopedBadgeShape(lobes = 12, depthFraction = 0.08f),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        tonalElevation = 4.dp,
                        modifier = Modifier
                            .size(160.dp)
                            .align(Alignment.Center)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CartoonCharacterAvatar(
                                species = event.species,
                                palette = event.color,
                                mood = CompanionMood.RADIANT,
                                equippedAccessory = event.equippedAccessory,
                                favoriteTreat = event.treat,
                                isCelebrating = true,
                                size = 144.dp,
                                contentDescriptionText = "Radiant ${event.companionName} celebrating"
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.companion_celebration_title),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${event.companionName} earned +${event.bonusPoints} bonus Health Points! You're on a ${event.newStreak}-day streak (${event.totalGoalsHit} goals hit).",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AnimatedVisibility(visible = event.newlyUnlockedReward != null) {
                    event.newlyUnlockedReward?.let { reward ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "NEW WEARABLE UNLOCKED FOR ${event.companionName.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = reward.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = reward.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("dismiss_celebration_button")
            ) {
                Text(stringResource(R.string.companion_celebration_cta))
            }
        }
    )
}
