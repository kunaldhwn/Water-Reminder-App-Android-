package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CompanionCatalog
import com.example.data.CompanionMood
import com.example.data.CompanionReward
import com.example.ui.character.CartoonCharacterAvatar
import com.example.ui.theme.ExpressiveMorphCard
import com.example.ui.theme.HydroTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.scallopedBadgeShape

@Composable
fun CompanionScreen(
    dashboard: HydrationDashboard,
    onEquipReward: (String) -> Unit,
    onOpenCustomizeBuddy: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val profile = dashboard.profile

    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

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
            item(key = "companion_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("wardrobe_back_button")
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
                            text = "${profile.companionName}'s Wardrobe",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${profile.unlockedRewards.size} of ${CompanionCatalog.rewards.size} wearables unlocked",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenCustomizeBuddy,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("wardrobe_customize_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Brush,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Edit")
                    }
                }
            }

            // Live Cartoon Buddy Try-On Stage
            item(key = "companion_spotlight") {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(215.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            CartoonCharacterAvatar(
                                species = dashboard.characterSpecies,
                                palette = dashboard.characterColor,
                                mood = dashboard.companionMood,
                                equippedAccessory = profile.equippedAccessory,
                                favoriteTreat = dashboard.characterTreat,
                                isCelebrating = dashboard.isCharacterCelebrating,
                                size = 195.dp,
                                contentDescriptionText = "${profile.companionName} wearing ${dashboard.equippedReward?.title ?: "no accessory"}"
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        // 3-Stage Mood Legend
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MoodStagePill(
                                label = "Thirsty",
                                threshold = "<35%",
                                active = dashboard.companionMood == CompanionMood.THIRSTY,
                                modifier = Modifier.weight(1f)
                            )
                            MoodStagePill(
                                label = "Happy",
                                threshold = "35–99%",
                                active = dashboard.companionMood == CompanionMood.HAPPY,
                                modifier = Modifier.weight(1f)
                            )
                            MoodStagePill(
                                label = "Radiant",
                                threshold = "100%+",
                                active = dashboard.companionMood == CompanionMood.RADIANT,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Expressive Streak & Milestones Metric Row
            item(key = "streak_metrics") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatHighlightCard(
                        icon = Icons.Rounded.LocalFireDepartment,
                        value = "${profile.currentStreak}",
                        label = "Day Streak",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    StatHighlightCard(
                        icon = Icons.Rounded.EmojiEvents,
                        value = "${profile.totalGoalsHit}",
                        label = "Goals Hit",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    StatHighlightCard(
                        icon = Icons.Rounded.Stars,
                        value = "${profile.healthPoints}",
                        label = "Health Pts",
                        containerColor = HydroTheme.extended.sageContainer,
                        contentColor = HydroTheme.extended.onSageContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 7-Day Hydration History Expressive Bar Chart
            item(key = "weekly_chart") {
                WeeklyHydrationChartCard(history = dashboard.weeklyHistory)
            }

            // Unlockable Wearables Header
            item(key = "rewards_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.companion_rewards_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Tap any unlocked wearable to dress up ${profile.companionName} right away!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 2-column Scalloped Expressive Reward Grid
            val chunkedRewards = CompanionCatalog.rewards.chunked(2)
            items(chunkedRewards.size, key = { idx -> "reward_row_$idx" }) { rowIndex ->
                val rowItems = chunkedRewards[rowIndex]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { reward ->
                        val isUnlocked = reward.id in profile.unlockedRewards || reward.requiredGoalsHit == 0
                        val isEquipped = profile.equippedAccessory == reward.id
                        RewardKeepsakeCard(
                            reward = reward,
                            unlocked = isUnlocked,
                            equipped = isEquipped,
                            totalGoalsHit = profile.totalGoalsHit.toInt(),
                            onClick = {
                                if (isUnlocked) {
                                    onEquipReward(if (isEquipped) "none" else reward.id)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MoodStagePill(
    label: String,
    threshold: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = threshold,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatHighlightCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = JetBrainsMonoFontFamily
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WeeklyHydrationChartCard(history: List<DailyHistoryBar>) {
    val barActiveColor = HydroTheme.extended.waterWave
    val barGoalHitColor = HydroTheme.extended.sage
    val barEmptyColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val goalLineColor = MaterialTheme.colorScheme.tertiary

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.companion_week_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val goalDays = history.count { it.reachedGoal }
                Text(
                    text = "$goalDays / 7 goals hit",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(16.dp))

            val maxVal = maxOf(
                history.maxOfOrNull { it.goalMl } ?: 2400,
                history.maxOfOrNull { it.totalMl } ?: 2400
            ).coerceAtLeast(500)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
            ) {
                if (history.isEmpty()) return@Canvas
                val goalMl = history.last().goalMl
                val goalY = size.height * (1f - (goalMl.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f))

                drawLine(
                    color = goalLineColor.copy(alpha = 0.65f),
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )

                val slotWidth = size.width / history.size
                val barWidth = (slotWidth * 0.46f).coerceAtMost(28.dp.toPx())
                val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

                history.forEachIndexed { index, day ->
                    val left = index * slotWidth + (slotWidth - barWidth) / 2f
                    drawRoundRect(
                        color = barEmptyColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = radius
                    )
                    if (day.totalMl > 0) {
                        val frac = (day.totalMl.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                        val barH = size.height * frac
                        drawRoundRect(
                            color = if (day.reachedGoal) barGoalHitColor else barActiveColor,
                            topLeft = Offset(left, size.height - barH),
                            size = Size(barWidth, barH),
                            cornerRadius = radius
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                history.forEach { day ->
                    Text(
                        text = day.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (day.reachedGoal) HydroTheme.extended.sage else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RewardKeepsakeCard(
    reward: CompanionReward,
    unlocked: Boolean,
    equipped: Boolean,
    totalGoalsHit: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ExpressiveMorphCard(
        selected = equipped,
        onClick = onClick,
        containerColor = when {
            equipped -> MaterialTheme.colorScheme.tertiaryContainer
            unlocked -> MaterialTheme.colorScheme.surfaceContainerLowest
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        contentColor = if (equipped) {
            MaterialTheme.colorScheme.onTertiaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        modifier = modifier.testTag("reward_card_${reward.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .alpha(if (unlocked) 1f else 0.72f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = scallopedBadgeShape(lobes = 10, depthFraction = 0.09f),
                color = when {
                    equipped -> MaterialTheme.colorScheme.tertiary
                    unlocked -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                },
                modifier = Modifier.size(62.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when {
                            !unlocked -> Icons.Rounded.Lock
                            equipped -> Icons.Rounded.CheckCircle
                            else -> Icons.Rounded.AutoAwesome
                        },
                        contentDescription = reward.title,
                        tint = when {
                            equipped -> MaterialTheme.colorScheme.onTertiary
                            unlocked -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = reward.title,
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = reward.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(10.dp))

            Surface(
                shape = CircleShape,
                color = when {
                    equipped -> MaterialTheme.colorScheme.tertiary
                    unlocked -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                }
            ) {
                Text(
                    text = when {
                        equipped -> stringResource(R.string.companion_equipped)
                        unlocked -> stringResource(R.string.companion_equip)
                        else -> "${totalGoalsHit.coerceAtMost(reward.requiredGoalsHit)}/${reward.requiredGoalsHit} goals"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        equipped -> MaterialTheme.colorScheme.onTertiary
                        unlocked -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
