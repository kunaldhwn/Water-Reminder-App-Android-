package com.example.ui.character

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CharacterTreat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class TreatDropEvent(
    val eventId: Long,
    val treat: CharacterTreat,
    val pointsEarned: Int,
    val isGoalShower: Boolean
)

private data class FallingTreatParticle(
    val startXFraction: Float,
    val startDelayFraction: Float,
    val speedMultiplier: Float,
    val radiusDp: Float,
    val initialRotation: Float,
    val spinSpeed: Float,
    val swayAmplitudeDp: Float,
    val swayFrequency: Float
)

/**
 * Edge-to-edge full-screen treat shower!
 * - Regular drink increments (e.g. 800 ml): full-screen falling cookies/berries + haptic feedback ONLY.
 * - Daily Goal Hit (`isGoalShower == true`): giant treat rain + golden burst + happy music (unless muted)
 *   + a built-in button to minimize/mute the celebration music immediately!
 */
@Composable
fun FallingTreatOverlay(
    event: TreatDropEvent?,
    isMusicMuted: Boolean,
    onToggleMuteMusic: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val progress = remember { Animatable(0f) }

    val particles = remember(event?.eventId) {
        if (event == null) {
            emptyList()
        } else {
            val count = if (event.isGoalShower) 72 else 42
            val rng = Random(event.eventId)
            List(count) { idx ->
                val isHeroGiant = event.isGoalShower && idx % 6 == 0
                FallingTreatParticle(
                    startXFraction = rng.nextFloat().coerceIn(0.03f, 0.97f),
                    startDelayFraction = rng.nextFloat() * 0.48f,
                    speedMultiplier = 0.85f + rng.nextFloat() * 0.65f,
                    radiusDp = when {
                        isHeroGiant -> 28f + rng.nextFloat() * 14f
                        event.isGoalShower -> 16f + rng.nextFloat() * 16f
                        else -> 15f + rng.nextFloat() * 14f
                    },
                    initialRotation = rng.nextFloat() * 360f,
                    spinSpeed = (if (rng.nextBoolean()) 1f else -1f) * (170f + rng.nextFloat() * 260f),
                    swayAmplitudeDp = 10f + rng.nextFloat() * 24f,
                    swayFrequency = 4f + rng.nextFloat() * 5f
                )
            }
        }
    }

    LaunchedEffect(event?.eventId) {
        if (event != null) {
            HapticCookieFeedback.triggerCookieDropVibration(
                context = context,
                isGoalCelebration = event.isGoalShower
            )
            // Happy celebration music ONLY plays when hitting the daily goal (and not muted)
            if (event.isGoalShower && !isMusicMuted) {
                CelebrationSoundEngine.playGoalCelebrationMusic()
            }

            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = if (event.isGoalShower) 3200 else 2300,
                    easing = LinearEasing
                )
            )
            onFinished()
        }
    }

    // Stop music immediately if user taps mute while celebration is running
    LaunchedEffect(isMusicMuted) {
        if (isMusicMuted) {
            CelebrationSoundEngine.stop()
        }
    }

    if (event != null) {
        val burstColor = MaterialTheme.colorScheme.tertiary
        val primaryGlow = MaterialTheme.colorScheme.primary

        Box(modifier = modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = progress.value

                // Big celebratory radial flash & rays ONLY on daily goal completion
                if (event.isGoalShower && t < 0.58f) {
                    val flashAlpha = (sin((t / 0.58f) * PI).toFloat() * 0.25f).coerceIn(0f, 0.28f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                burstColor.copy(alpha = flashAlpha),
                                primaryGlow.copy(alpha = flashAlpha * 0.45f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.42f),
                            radius = maxOf(size.width, size.height) * 0.85f
                        )
                    )

                    val burstCenter = Offset(size.width * 0.5f, size.height * 0.42f)
                    val rayCount = 12
                    val rayRadius = size.minDimension * (0.25f + t * 0.85f)
                    for (r in 0 until rayCount) {
                        val angle = (r * (2.0 * PI / rayCount) + t * 1.4).toFloat()
                        val sx = burstCenter.x + cos(angle) * rayRadius
                        val sy = burstCenter.y + sin(angle) * rayRadius
                        drawCircle(
                            color = if (r % 2 == 0) Color(0xFFFFCA3A).copy(alpha = flashAlpha * 2.5f)
                            else burstColor.copy(alpha = flashAlpha * 2.5f),
                            radius = (7.dp.toPx()) * (1f - t),
                            center = Offset(sx, sy)
                        )
                    }
                }

                // Full-screen cascading treats on EVERY drink log!
                particles.forEach { p ->
                    val localT = ((t - p.startDelayFraction) / (1f - p.startDelayFraction * 0.62f)) * p.speedMultiplier
                    if (localT in 0f..1.20f) {
                        val radiusPx = p.radiusDp.dp.toPx()
                        val easedY = localT * localT * 0.36f + localT * 0.64f
                        val y = -radiusPx * 2.4f + easedY * (size.height + radiusPx * 5.2f)
                        val x = size.width * p.startXFraction +
                            sin(localT * p.swayFrequency) * p.swayAmplitudeDp.dp.toPx()
                        val rotation = p.initialRotation + localT * p.spinSpeed

                        drawCartoonTreat(
                            treat = event.treat,
                            center = Offset(x, y),
                            radius = radiusPx,
                            rotationDeg = rotation
                        )
                    }
                }
            }

            // Floating Banner (includes instant Minimize/Mute Music button on Goal Celebration!)
            AnimatedVisibility(
                visible = progress.value in 0.03f..0.88f,
                enter = slideInVertically { -it } + scaleIn(
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                ) + fadeIn(),
                exit = slideOutVertically { -it } + scaleOut() + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 14.dp, start = 16.dp, end = 16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (event.isGoalShower) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (event.isGoalShower) {
                        MaterialTheme.colorScheme.onTertiary
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    shadowElevation = 10.dp
                ) {
                    Row(
                        modifier = Modifier.padding(
                            start = 18.dp,
                            end = if (event.isGoalShower) 6.dp else 18.dp,
                            top = 6.dp,
                            bottom = 6.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (event.isGoalShower) {
                                "GOAL CRUSHED! +${event.pointsEarned} Health Pts!"
                            } else if (event.pointsEarned > 0) {
                                "+${event.pointsEarned} Health Pts • ${event.treat.cheerText}"
                            } else {
                                event.treat.cheerText
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (event.isGoalShower) {
                            Spacer(Modifier.width(4.dp))
                            IconButton(
                                onClick = onToggleMuteMusic,
                                modifier = Modifier.testTag("overlay_mute_music_button")
                            ) {
                                Icon(
                                    imageVector = if (isMusicMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                    contentDescription = if (isMusicMuted) "Unmute goal music" else "Mute goal music",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
