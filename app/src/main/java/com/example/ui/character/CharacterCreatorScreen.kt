package com.example.ui.character

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLevel
import com.example.data.CharacterColorPalette
import com.example.data.CharacterSpecies
import com.example.data.CharacterTreat
import com.example.data.ClimateLevel
import com.example.data.CompanionMood
import com.example.data.HydrationCalculator
import com.example.ui.theme.ExpressiveMorphCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterCreatorScreen(
    initialName: String,
    initialSpecies: CharacterSpecies,
    initialColor: CharacterColorPalette,
    initialTreat: CharacterTreat,
    equippedAccessory: String,
    initialDailyGoalMl: Long = 2400L,
    initialActivityLevel: ActivityLevel = ActivityLevel.LESS_ACTIVE,
    initialWeightKg: Double = 70.0,
    isOnboarding: Boolean,
    onCancel: (() -> Unit)? = null,
    onSave: (
        name: String,
        species: CharacterSpecies,
        color: CharacterColorPalette,
        treat: CharacterTreat,
        dailyGoalMl: Long?,
        activityLevel: ActivityLevel?
    ) -> Unit
) {
    val context = LocalContext.current

    var buddyName by remember(initialName) { mutableStateOf(initialName.ifBlank { "Pip" }) }
    var species by remember(initialSpecies) { mutableStateOf(initialSpecies) }
    var colorPalette by remember(initialColor) { mutableStateOf(initialColor) }
    var treat by remember(initialTreat) { mutableStateOf(initialTreat) }
    var selectedActivity by remember(initialActivityLevel) { mutableStateOf(initialActivityLevel) }
    var goalSlider by remember(initialDailyGoalMl) {
        mutableFloatStateOf(initialDailyGoalMl.toFloat().coerceIn(1200f, 5000f))
    }

    var isPreviewCelebrating by remember { mutableStateOf(false) }
    var previewDropTrigger by remember { mutableLongStateOf(0L) }

    LaunchedEffect(previewDropTrigger) {
        if (previewDropTrigger > 0L) {
            isPreviewCelebrating = true
            HapticCookieFeedback.triggerCookieDropVibration(context, isGoalCelebration = false)
            delay(1400)
            isPreviewCelebrating = false
        }
    }

    val suggestedNames = listOf("Pip", "Mochi", "Boba", "Pebble", "Nori", "Splash")
    val roundedGoalMl = ((goalSlider / 50f).roundToInt() * 50).coerceIn(1200, 5000)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "creator_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isOnboarding && onCancel != null) {
                        IconButton(
                            onClick = onCancel,
                            modifier = Modifier.testTag("creator_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isOnboarding) "Create Your Habit Buddy" else "Customize Your Buddy",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (isOnboarding) {
                                "Design your cartoon friend & pick your daily water goal!"
                            } else {
                                "Change species, colors, falling treat reward, or name anytime."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Live Interactive Cartoon Stage
            item(key = "live_stage") {
                Surface(
                    shape = RoundedCornerShape(34.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 4.dp,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(220.dp)
                                .clickable { previewDropTrigger = System.currentTimeMillis() },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.size(192.dp)
                            ) {}
                            CartoonCharacterAvatar(
                                species = species,
                                palette = colorPalette,
                                mood = if (isPreviewCelebrating) CompanionMood.RADIANT else CompanionMood.HAPPY,
                                equippedAccessory = equippedAccessory,
                                favoriteTreat = treat,
                                isCelebrating = isPreviewCelebrating,
                                size = 205.dp,
                                contentDescriptionText = "Live preview of $buddyName"
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = buddyName.trim().ifBlank { "Pip" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${species.title} • Loves ${treat.title}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(12.dp))

                        FilledTonalButton(
                            onClick = { previewDropTrigger = System.currentTimeMillis() },
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("test_treat_drop_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cookie,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Drop a ${treat.title}!")
                        }
                    }
                }
            }

            // Step 1: Choose Species
            item(key = "pick_species") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "1. Pick a Cartoon Buddy",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    val rows = CharacterSpecies.entries.chunked(2)
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { item ->
                                val selected = species == item
                                ExpressiveMorphCard(
                                    selected = selected,
                                    onClick = { species = item },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("species_${item.key}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CartoonCharacterAvatar(
                                            species = item,
                                            palette = colorPalette,
                                            mood = CompanionMood.HAPPY,
                                            equippedAccessory = "none",
                                            size = 48.dp
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = item.tagline,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Step 2: Choose Color Palette
            item(key = "pick_color") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "2. Choose Buddy Color",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CharacterColorPalette.entries.forEach { swatch ->
                            val selected = colorPalette == swatch
                            val scale by animateFloatAsState(
                                targetValue = if (selected) 1.12f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "swatch_scale"
                            )
                            Surface(
                                onClick = { colorPalette = swatch },
                                shape = CircleShape,
                                color = swatch.body,
                                border = if (selected) {
                                    BorderStroke(3.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    BorderStroke(1.dp, swatch.outline.copy(alpha = 0.25f))
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .scale(scale)
                                    .testTag("color_${swatch.key}")
                            ) {
                                if (selected) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = swatch.title,
                                            tint = swatch.outline,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Step 3: Choose Falling Treat Reward
            item(key = "pick_treat") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "3. Choose Falling Drink Reward",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    val rows = CharacterTreat.entries.chunked(2)
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { item ->
                                val selected = treat == item
                                ExpressiveMorphCard(
                                    selected = selected,
                                    onClick = {
                                        treat = item
                                        previewDropTrigger = System.currentTimeMillis()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("treat_${item.key}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Canvas(modifier = Modifier.size(32.dp)) {
                                            drawCartoonTreat(
                                                treat = item,
                                                center = Offset(size.width / 2f, size.height / 2f),
                                                radius = size.minDimension * 0.44f
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Step 4: Name Your Buddy
            item(key = "pick_name") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "4. Name Your Buddy",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    OutlinedTextField(
                        value = buddyName,
                        onValueChange = { if (it.length <= 24) buddyName = it },
                        label = { Text("Buddy Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("buddy_name_input")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        suggestedNames.forEach { suggestion ->
                            Surface(
                                onClick = { buddyName = suggestion },
                                shape = CircleShape,
                                color = if (buddyName == suggestion) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                ) {
                                    Text(
                                        text = suggestion,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Step 5 (Onboarding): Choose Your Daily Hydration Target!
            if (isOnboarding) {
                item(key = "pick_daily_target") {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.WaterDrop,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "5. Daily Water Target",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    text = "$roundedGoalMl ml",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Text(
                                text = "Pick how active you are or slide to set your daily goal (editable anytime in Setup).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ActivityLevel.entries.forEach { level ->
                                    val recMl = HydrationCalculator.calculateForTier(
                                        weightKg = initialWeightKg,
                                        activityLevel = level,
                                        climateLevel = ClimateLevel.TEMPERATE
                                    )
                                    val isSelected = selectedActivity == level
                                    Surface(
                                        onClick = {
                                            selectedActivity = level
                                            goalSlider = recMl.toFloat().coerceIn(1200f, 5000f)
                                        },
                                        shape = RoundedCornerShape(20.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        border = if (isSelected) {
                                            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                        } else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("onboarding_activity_${level.key}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = level.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "$recMl ml",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }

                            Slider(
                                value = goalSlider,
                                onValueChange = { goalSlider = it },
                                valueRange = 1200f..5000f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_goal_slider")
                            )
                        }
                    }
                }
            }

            // Final Expressive CTA
            item(key = "save_buddy_cta") {
                val displayName = buddyName.trim().ifBlank { "Pip" }
                Button(
                    onClick = {
                        onSave(
                            displayName,
                            species,
                            colorPalette,
                            treat,
                            if (isOnboarding) roundedGoalMl.toLong() else null,
                            if (isOnboarding) selectedActivity else null
                        )
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .testTag("finish_character_creator_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (isOnboarding) "Meet $displayName! ($roundedGoalMl ml/day)" else "Save $displayName",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
