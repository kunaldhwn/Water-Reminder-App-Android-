package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActivityLevel
import com.example.data.ClimateLevel
import com.example.data.HydrationCalculator
import com.example.ui.theme.ExpressiveMorphCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@Composable
fun GoalsScreen(
    dashboard: HydrationDashboard,
    onSaveSmartGoal: (Long, Double, Boolean, ActivityLevel, ClimateLevel) -> Unit,
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val profile = dashboard.profile

    var weightKg by remember(profile.weightKg) { mutableDoubleStateOf(profile.weightKg) }
    var useMetric by remember(profile.useMetricWeight) { mutableStateOf(profile.useMetricWeight) }
    var selectedActivity by remember(profile.activityLevel) {
        mutableStateOf(ActivityLevel.fromKey(profile.activityLevel))
    }
    var selectedClimate by remember(profile.climateLevel) {
        mutableStateOf(ClimateLevel.fromKey(profile.climateLevel))
    }
    var customGoalSlider by remember(profile.dailyGoalMl) {
        mutableFloatStateOf(profile.dailyGoalMl.toFloat().coerceIn(1000f, 5500f))
    }

    val breakdown = remember(weightKg, selectedActivity, selectedClimate) {
        HydrationCalculator.calculateBreakdown(
            weightKg = weightKg,
            selectedActivity = selectedActivity,
            climateLevel = selectedClimate
        )
    }

    val bottleSize = profile.bottleSizeMl.toInt().coerceAtLeast(100)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .let { if (onBack != null) it.safeDrawingPadding() else it },
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "goals_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("goals_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.goals_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.goals_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Personal Data Card (Weight + Metric/Imperial + Climate)
            item(key = "body_data_card") {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.goals_weight_label),
                                style = MaterialTheme.typography.titleMedium
                            )

                            // Expressive kg / lbs segmented pill toggle
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Row(modifier = Modifier.padding(3.dp)) {
                                    UnitToggleChip(
                                        label = "kg",
                                        selected = useMetric,
                                        onClick = { useMetric = true },
                                        testTag = "unit_kg_chip"
                                    )
                                    UnitToggleChip(
                                        label = "lbs",
                                        selected = !useMetric,
                                        onClick = { useMetric = false },
                                        testTag = "unit_lbs_chip"
                                    )
                                }
                            }
                        }

                        val displayWeightText = if (useMetric) {
                            "${weightKg.roundToInt()} kg"
                        } else {
                            "${HydrationCalculator.kgToLbs(weightKg).roundToInt()} lbs"
                        }

                        Text(
                            text = displayWeightText,
                            style = MaterialTheme.typography.displaySmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Slider(
                            value = weightKg.toFloat().coerceIn(35f, 160f),
                            onValueChange = { weightKg = it.toDouble() },
                            valueRange = 35f..160f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("weight_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.goals_climate_label),
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ClimateLevel.entries.forEach { climate ->
                                val isSelected = selectedClimate == climate
                                Surface(
                                    onClick = { selectedClimate = climate },
                                    shape = CircleShape,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    contentColor = if (isSelected) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("climate_${climate.key}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = climate.title,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Activity Tier Comparison Cards: Not Active vs Less Active vs Active
            item(key = "activity_comparison_title") {
                Text(
                    text = stringResource(R.string.goals_activity_comparison_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item(key = "activity_tier_cards") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ActivityRecommendationCard(
                        level = ActivityLevel.NOT_ACTIVE,
                        icon = Icons.Rounded.Weekend,
                        recommendedMl = breakdown.notActiveMl,
                        bottleSizeMl = bottleSize,
                        selected = selectedActivity == ActivityLevel.NOT_ACTIVE,
                        onSelect = {
                            selectedActivity = ActivityLevel.NOT_ACTIVE
                            customGoalSlider = breakdown.notActiveMl.toFloat()
                        }
                    )
                    ActivityRecommendationCard(
                        level = ActivityLevel.LESS_ACTIVE,
                        icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                        recommendedMl = breakdown.lessActiveMl,
                        bottleSizeMl = bottleSize,
                        selected = selectedActivity == ActivityLevel.LESS_ACTIVE,
                        onSelect = {
                            selectedActivity = ActivityLevel.LESS_ACTIVE
                            customGoalSlider = breakdown.lessActiveMl.toFloat()
                        }
                    )
                    ActivityRecommendationCard(
                        level = ActivityLevel.ACTIVE,
                        icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                        recommendedMl = breakdown.activeMl,
                        bottleSizeMl = bottleSize,
                        selected = selectedActivity == ActivityLevel.ACTIVE,
                        onSelect = {
                            selectedActivity = ActivityLevel.ACTIVE
                            customGoalSlider = breakdown.activeMl.toFloat()
                        }
                    )
                }
            }

            // Primary Apply Recommended Goal CTA
            item(key = "apply_smart_goal_cta") {
                Button(
                    onClick = {
                        onSaveSmartGoal(
                            breakdown.recommendedMl.toLong(),
                            weightKg,
                            useMetric,
                            selectedActivity,
                            selectedClimate
                        )
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("apply_smart_goal_button")
                ) {
                    Text(
                        text = stringResource(R.string.goals_apply_button, breakdown.recommendedMl),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            // Manual Fine-Tune Daily Goal Card
            item(key = "manual_goal_card") {
                val roundedCustom = ((customGoalSlider / 50f).roundToInt() * 50).coerceIn(1000, 6000)
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.goals_manual_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "$roundedCustom ml",
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = customGoalSlider,
                            onValueChange = { customGoalSlider = it },
                            valueRange = 1000f..5500f,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FilledTonalButton(
                            onClick = {
                                onSaveSmartGoal(
                                    roundedCustom.toLong(),
                                    weightKg,
                                    useMetric,
                                    selectedActivity,
                                    selectedClimate
                                )
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_custom_goal_button")
                        ) {
                            Text(
                                text = "Save Custom Goal ($roundedCustom ml)",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun UnitToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun ActivityRecommendationCard(
    level: ActivityLevel,
    icon: ImageVector,
    recommendedMl: Int,
    bottleSizeMl: Int,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val bottlesText = String.format("%.1f", recommendedMl.toDouble() / bottleSizeMl.toDouble())

    ExpressiveMorphCard(
        selected = selected,
        onClick = onSelect,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("activity_card_${level.key}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = level.title,
                        tint = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = level.title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (selected) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = level.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$recommendedMl ml",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "~$bottlesText bottles",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
