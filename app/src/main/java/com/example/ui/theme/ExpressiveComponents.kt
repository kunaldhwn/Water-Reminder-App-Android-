package com.example.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Material 3 Expressive scalloped organic badge shape (10-petal soft cookie / sunburst)
 * used for Pip's unlocked hydration keepsakes and milestone emblems.
 */
fun scallopedBadgeShape(lobes: Int = 10, depthFraction: Float = 0.09f): GenericShape =
    GenericShape { size, _ ->
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseRadius = minOf(cx, cy) * (1f - depthFraction)
        val amplitude = minOf(cx, cy) * depthFraction
        val steps = 180
        for (i in 0..steps) {
            val theta = (i.toFloat() / steps) * (2f * PI.toFloat())
            val r = baseRadius + amplitude * cos(lobes * theta)
            val x = cx + r * cos(theta)
            val y = cy + r * sin(theta)
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

/**
 * Material 3 Expressive animated wavy progress bar with bouncy spring progress updates.
 */
@Composable
fun WavyHydrationProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 18.dp,
    activeColor: Color = HydroTheme.extended.waterWave,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentDescriptionText: String = "Hydration progress"
) {
    val clampedTarget = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "hydration_progress_spring"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "wave_phase")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase_angle"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = contentDescriptionText }
    ) {
        val strokeWidth = size.height * 0.34f
        val centerY = size.height / 2f
        val startX = strokeWidth / 2f
        val endX = size.width - strokeWidth / 2f
        val usableWidth = (endX - startX).coerceAtLeast(1f)
        val fillEndX = startX + usableWidth * animatedProgress

        // Inactive rounded track after the active wave
        val trackStartX = if (animatedProgress > 0.02f) (fillEndX + strokeWidth * 0.7f).coerceAtMost(endX) else startX
        if (trackStartX < endX) {
            drawLine(
                color = trackColor,
                start = Offset(trackStartX, centerY),
                end = Offset(endX, centerY),
                strokeWidth = strokeWidth * 0.78f,
                cap = StrokeCap.Round
            )
        }

        // Expressive animated sinusoidal active wave
        if (animatedProgress > 0.005f) {
            val amplitude = (size.height * 0.22f) * (if (clampedTarget >= 1f) 0.55f else 1f)
            val wavelength = 34.dp.toPx().coerceAtLeast(24f)
            val path = Path()
            val sampleStep = 3f
            var x = startX
            var isFirst = true
            while (x <= fillEndX) {
                val angle = ((x - startX) / wavelength) * (2f * PI.toFloat()) - phase
                val y = centerY + sin(angle) * amplitude
                if (isFirst) {
                    path.moveTo(x, y)
                    isFirst = false
                } else {
                    path.lineTo(x, y)
                }
                x += sampleStep
            }
            val finalAngle = ((fillEndX - startX) / wavelength) * (2f * PI.toFloat()) - phase
            path.lineTo(fillEndX, centerY + sin(finalAngle) * amplitude)

            drawPath(
                path = path,
                color = activeColor,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Material 3 Expressive selectable container whose corners morph with spring physics
 * when selected (pill-rounded when active, soft squircle when idle) and gives tactile press scale.
 */
@Composable
fun ExpressiveMorphCard(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    },
    contentColor: Color = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    },
    tonalElevation: Dp = if (selected) 4.dp else 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "morph_card_scale"
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 30.dp else 18.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "morph_card_corner"
    )

    Surface(
        onClick = onClick,
        modifier = modifier.scale(scale),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        interactionSource = interactionSource
    ) {
        Box(contentAlignment = Alignment.Center, content = content)
    }
}
