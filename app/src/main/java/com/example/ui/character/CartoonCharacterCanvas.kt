package com.example.ui.character

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.CharacterColorPalette
import com.example.data.CharacterSpecies
import com.example.data.CharacterTreat
import com.example.data.CompanionMood
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Fully interactive, animated cartoon character drawn with Jetpack Compose Canvas.
 * Supports 4 customizable species, 6 color palettes, 8 wearable accessories, mood faces,
 * breathing/blinking idle motion, and joyful cookie-catching celebration jumps!
 */
@Composable
fun CartoonCharacterAvatar(
    species: CharacterSpecies,
    palette: CharacterColorPalette,
    mood: CompanionMood,
    equippedAccessory: String,
    favoriteTreat: CharacterTreat = CharacterTreat.COOKIE,
    isCelebrating: Boolean = false,
    size: Dp = 180.dp,
    modifier: Modifier = Modifier,
    contentDescriptionText: String = "Cartoon habit buddy"
) {
    val infinite = rememberInfiniteTransition(label = "buddy_idle")
    val breath by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "buddy_breath"
    )
    val blinkCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "buddy_blink"
    )

    val jumpProgress by animateFloatAsState(
        targetValue = if (isCelebrating) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "buddy_jump"
    )

    val isBlinking = !isCelebrating && blinkCycle in 0.93f..0.98f

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = contentDescriptionText }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val bobY = sin(breath) * h * 0.018f - jumpProgress * h * 0.08f
        val cy = h * 0.56f + bobY
        val bodyRadius = minOf(w, h) * 0.30f
        val strokeW = (minOf(w, h) * 0.024f).coerceAtLeast(2.2f)

        // Soft grounding shadow
        val shadowScale = (1f - jumpProgress * 0.25f).coerceIn(0.65f, 1f)
        drawOval(
            color = palette.outline.copy(alpha = 0.14f),
            topLeft = Offset(cx - bodyRadius * 0.92f * shadowScale, h * 0.86f),
            size = Size(bodyRadius * 1.84f * shadowScale, h * 0.075f)
        )

        // Species back features (tail / gills)
        drawSpeciesBackFeatures(species, palette, cx, cy, bodyRadius, strokeW, breath)

        // Main plump cartoon body
        val bodyTop = cy - bodyRadius * 0.95f
        val bodyHeight = bodyRadius * 1.98f
        val bodyWidth = bodyRadius * 1.92f
        drawRoundRect(
            color = palette.body,
            topLeft = Offset(cx - bodyWidth / 2f, bodyTop),
            size = Size(bodyWidth, bodyHeight),
            cornerRadius = CornerRadius(bodyRadius * 0.96f, bodyRadius * 0.96f)
        )
        drawRoundRect(
            color = palette.outline,
            topLeft = Offset(cx - bodyWidth / 2f, bodyTop),
            size = Size(bodyWidth, bodyHeight),
            cornerRadius = CornerRadius(bodyRadius * 0.96f, bodyRadius * 0.96f),
            style = Stroke(width = strokeW)
        )

        // Cream belly patch
        drawOval(
            color = palette.belly,
            topLeft = Offset(cx - bodyRadius * 0.58f, cy + bodyRadius * 0.06f),
            size = Size(bodyRadius * 1.16f, bodyRadius * 0.88f)
        )

        // Species ears (drawn cleanly over head silhouette)
        drawSpeciesEars(species, palette, cx, cy, bodyRadius, strokeW)

        // Cute paws (raise enthusiastically when celebrating!)
        val pawLift = jumpProgress * bodyRadius * 0.42f
        drawCircle(
            color = palette.accent,
            radius = bodyRadius * 0.21f,
            center = Offset(cx - bodyRadius * 0.72f, cy + bodyRadius * 0.34f - pawLift)
        )
        drawCircle(
            color = palette.outline,
            radius = bodyRadius * 0.21f,
            center = Offset(cx - bodyRadius * 0.72f, cy + bodyRadius * 0.34f - pawLift),
            style = Stroke(width = strokeW * 0.85f)
        )
        drawCircle(
            color = palette.accent,
            radius = bodyRadius * 0.21f,
            center = Offset(cx + bodyRadius * 0.72f, cy + bodyRadius * 0.34f - pawLift)
        )
        drawCircle(
            color = palette.outline,
            radius = bodyRadius * 0.21f,
            center = Offset(cx + bodyRadius * 0.72f, cy + bodyRadius * 0.34f - pawLift),
            style = Stroke(width = strokeW * 0.85f)
        )

        // Feet
        drawOval(
            color = palette.accent,
            topLeft = Offset(cx - bodyRadius * 0.56f, cy + bodyRadius * 0.88f),
            size = Size(bodyRadius * 0.40f, bodyRadius * 0.22f)
        )
        drawOval(
            color = palette.accent,
            topLeft = Offset(cx + bodyRadius * 0.16f, cy + bodyRadius * 0.88f),
            size = Size(bodyRadius * 0.40f, bodyRadius * 0.22f)
        )

        // Facial features (eyes, snout, whiskers, rosy cheeks, mood mouth)
        drawBuddyFace(
            species = species,
            palette = palette,
            mood = mood,
            cx = cx,
            cy = cy,
            r = bodyRadius,
            strokeW = strokeW,
            isBlinking = isBlinking,
            isCelebrating = isCelebrating
        )

        // Equipped wearable accessory
        drawAccessory(
            accessoryId = equippedAccessory,
            palette = palette,
            cx = cx,
            cy = cy,
            r = bodyRadius,
            strokeW = strokeW,
            breath = breath
        )

        // Hero falling treat right beside buddy's paws when celebrating!
        if (jumpProgress > 0.12f) {
            val treatCenter = Offset(
                cx + bodyRadius * 0.62f,
                cy - bodyRadius * 0.15f - (1f - jumpProgress) * bodyRadius * 0.9f
            )
            drawCartoonTreat(
                treat = favoriteTreat,
                center = treatCenter,
                radius = bodyRadius * 0.34f * jumpProgress,
                rotationDeg = jumpProgress * 22f
            )
        }

        // Radiant sparkles around buddy when goal reached or celebrating
        if (mood == CompanionMood.RADIANT || isCelebrating) {
            val sparkleAlpha = (0.65f + 0.35f * sin(breath * 2f)).coerceIn(0.3f, 1f)
            drawSparkleStar(
                center = Offset(cx - bodyRadius * 1.15f, cy - bodyRadius * 0.75f),
                radius = bodyRadius * 0.17f,
                color = Color(0xFFFFCA3A).copy(alpha = sparkleAlpha)
            )
            drawSparkleStar(
                center = Offset(cx + bodyRadius * 1.18f, cy - bodyRadius * 0.62f),
                radius = bodyRadius * 0.14f,
                color = Color(0xFF5AD8F0).copy(alpha = sparkleAlpha)
            )
            drawSparkleStar(
                center = Offset(cx - bodyRadius * 0.98f, cy + bodyRadius * 0.60f),
                radius = bodyRadius * 0.12f,
                color = Color(0xFFFFCA3A).copy(alpha = sparkleAlpha)
            )
        }
    }
}

private fun DrawScope.drawSpeciesBackFeatures(
    species: CharacterSpecies,
    palette: CharacterColorPalette,
    cx: Float,
    cy: Float,
    r: Float,
    strokeW: Float,
    breath: Float
) {
    when (species) {
        CharacterSpecies.AXOLOTL -> {
            // Cute feathery axolotl gills on both sides of head
            val gillColor = palette.accent
            val sway = sin(breath) * 6f
            listOf(-1f, 1f).forEach { dir ->
                listOf(-0.45f, -0.18f, 0.08f).forEachIndexed { idx, yFrac ->
                    val start = Offset(cx + dir * r * 0.85f, cy + r * yFrac)
                    val end = Offset(cx + dir * r * (1.35f - idx * 0.05f), cy + r * (yFrac - 0.16f) + sway * dir)
                    drawLine(
                        color = gillColor,
                        start = start,
                        end = end,
                        strokeWidth = r * 0.16f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = palette.cheek,
                        radius = r * 0.09f,
                        center = end
                    )
                }
            }
        }
        CharacterSpecies.CAT -> {
            val tailPath = Path().apply {
                moveTo(cx + r * 0.75f, cy + r * 0.65f)
                cubicTo(
                    cx + r * 1.38f, cy + r * 0.55f,
                    cx + r * 1.42f, cy - r * 0.05f,
                    cx + r * 1.05f, cy - r * 0.10f + sin(breath) * 5f
                )
            }
            drawPath(
                path = tailPath,
                color = palette.accent,
                style = Stroke(width = r * 0.22f, cap = StrokeCap.Round)
            )
        }
        CharacterSpecies.OTTER -> {
            val tailPath = Path().apply {
                moveTo(cx + r * 0.70f, cy + r * 0.72f)
                quadraticTo(
                    cx + r * 1.35f, cy + r * 0.82f,
                    cx + r * 1.28f, cy + r * 0.36f + sin(breath) * 4f
                )
            }
            drawPath(
                path = tailPath,
                color = palette.accent,
                style = Stroke(width = r * 0.28f, cap = StrokeCap.Round)
            )
        }
        CharacterSpecies.BEAR -> {
            // Fluffy little bear tail puff
            drawCircle(
                color = palette.accent,
                radius = r * 0.20f,
                center = Offset(cx + r * 0.92f, cy + r * 0.66f)
            )
            drawCircle(
                color = palette.outline,
                radius = r * 0.20f,
                center = Offset(cx + r * 0.92f, cy + r * 0.66f),
                style = Stroke(width = strokeW * 0.8f)
            )
        }
    }
}

private fun DrawScope.drawSpeciesEars(
    species: CharacterSpecies,
    palette: CharacterColorPalette,
    cx: Float,
    cy: Float,
    r: Float,
    strokeW: Float
) {
    when (species) {
        CharacterSpecies.OTTER -> {
            listOf(-1f, 1f).forEach { dir ->
                val center = Offset(cx + dir * r * 0.66f, cy - r * 0.78f)
                drawCircle(color = palette.body, radius = r * 0.24f, center = center)
                drawCircle(color = palette.belly, radius = r * 0.12f, center = center)
                drawCircle(color = palette.outline, radius = r * 0.24f, center = center, style = Stroke(strokeW))
            }
        }
        CharacterSpecies.BEAR -> {
            listOf(-1f, 1f).forEach { dir ->
                val center = Offset(cx + dir * r * 0.68f, cy - r * 0.82f)
                drawCircle(color = palette.body, radius = r * 0.30f, center = center)
                drawCircle(color = palette.belly, radius = r * 0.16f, center = center)
                drawCircle(color = palette.outline, radius = r * 0.30f, center = center, style = Stroke(strokeW))
            }
        }
        CharacterSpecies.CAT -> {
            listOf(-1f, 1f).forEach { dir ->
                val earPath = Path().apply {
                    moveTo(cx + dir * r * 0.32f, cy - r * 0.84f)
                    lineTo(cx + dir * r * 0.78f, cy - r * 1.18f)
                    lineTo(cx + dir * r * 0.86f, cy - r * 0.56f)
                    close()
                }
                val innerPath = Path().apply {
                    moveTo(cx + dir * r * 0.44f, cy - r * 0.82f)
                    lineTo(cx + dir * r * 0.72f, cy - r * 1.03f)
                    lineTo(cx + dir * r * 0.76f, cy - r * 0.64f)
                    close()
                }
                drawPath(earPath, color = palette.body)
                drawPath(innerPath, color = palette.cheek.copy(alpha = 0.75f))
                drawPath(earPath, color = palette.outline, style = Stroke(strokeW, join = StrokeJoin.Round))
            }
        }
        CharacterSpecies.AXOLOTL -> {
            // Smooth aquatic crown — gills already frame the head!
        }
    }
}

private fun DrawScope.drawBuddyFace(
    species: CharacterSpecies,
    palette: CharacterColorPalette,
    mood: CompanionMood,
    cx: Float,
    cy: Float,
    r: Float,
    strokeW: Float,
    isBlinking: Boolean,
    isCelebrating: Boolean
) {
    val eyeY = cy - r * 0.30f
    val eyeOffsetX = r * 0.36f

    // Rosy cheeks
    val cheekAlpha = if (isCelebrating || mood == CompanionMood.RADIANT) 0.75f else 0.45f
    drawOval(
        color = palette.cheek.copy(alpha = cheekAlpha),
        topLeft = Offset(cx - r * 0.66f, eyeY + r * 0.14f),
        size = Size(r * 0.28f, r * 0.16f)
    )
    drawOval(
        color = palette.cheek.copy(alpha = cheekAlpha),
        topLeft = Offset(cx + r * 0.38f, eyeY + r * 0.14f),
        size = Size(r * 0.28f, r * 0.16f)
    )

    // Eyes
    listOf(-1f, 1f).forEach { dir ->
        val ex = cx + dir * eyeOffsetX
        when {
            isCelebrating || mood == CompanionMood.RADIANT -> {
                // Happy upturned joyful arcs ^ ^
                val arc = Path().apply {
                    moveTo(ex - r * 0.14f, eyeY + r * 0.02f)
                    quadraticTo(ex, eyeY - r * 0.18f, ex + r * 0.14f, eyeY + r * 0.02f)
                }
                drawPath(arc, color = palette.outline, style = Stroke(strokeW * 1.15f, cap = StrokeCap.Round))
            }
            isBlinking -> {
                drawLine(
                    color = palette.outline,
                    start = Offset(ex - r * 0.12f, eyeY),
                    end = Offset(ex + r * 0.12f, eyeY),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
            mood == CompanionMood.THIRSTY -> {
                // Slightly sleepy droopy eyes
                drawCircle(color = palette.outline, radius = r * 0.10f, center = Offset(ex, eyeY + r * 0.02f))
                drawLine(
                    color = palette.outline,
                    start = Offset(ex - r * 0.14f, eyeY - r * 0.06f),
                    end = Offset(ex + r * 0.14f, eyeY - r * 0.02f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
            else -> {
                // Bright sparkly cartoon eyes
                drawCircle(color = palette.outline, radius = r * 0.12f, center = Offset(ex, eyeY))
                drawCircle(color = Color.White, radius = r * 0.045f, center = Offset(ex - r * 0.035f, eyeY - r * 0.04f))
                drawCircle(color = Color.White, radius = r * 0.022f, center = Offset(ex + r * 0.04f, eyeY + r * 0.035f))
            }
        }
    }

    // Little thirst droplet on temple if thirsty
    if (mood == CompanionMood.THIRSTY && !isCelebrating) {
        val dropPath = Path().apply {
            val dx = cx + r * 0.64f
            val dy = eyeY - r * 0.34f
            moveTo(dx, dy)
            quadraticTo(dx + r * 0.13f, dy + r * 0.22f, dx, dy + r * 0.28f)
            quadraticTo(dx - r * 0.13f, dy + r * 0.22f, dx, dy)
            close()
        }
        drawPath(dropPath, color = Color(0xFF4CC9F0))
    }

    // Snout for Otter & Bear
    if (species == CharacterSpecies.OTTER || species == CharacterSpecies.BEAR) {
        drawOval(
            color = palette.belly,
            topLeft = Offset(cx - r * 0.28f, eyeY + r * 0.07f),
            size = Size(r * 0.56f, r * 0.34f)
        )
    }

    // Nose (for otter, bear, cat)
    if (species != CharacterSpecies.AXOLOTL) {
        drawOval(
            color = palette.outline,
            topLeft = Offset(cx - r * 0.10f, eyeY + r * 0.10f),
            size = Size(r * 0.20f, r * 0.13f)
        )
    }

    // Whiskers for Otter & Cat
    if (species == CharacterSpecies.OTTER || species == CharacterSpecies.CAT) {
        listOf(-1f, 1f).forEach { dir ->
            drawLine(
                color = palette.outline.copy(alpha = 0.7f),
                start = Offset(cx + dir * r * 0.36f, eyeY + r * 0.20f),
                end = Offset(cx + dir * r * 0.78f, eyeY + r * 0.15f),
                strokeWidth = strokeW * 0.65f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = palette.outline.copy(alpha = 0.7f),
                start = Offset(cx + dir * r * 0.36f, eyeY + r * 0.27f),
                end = Offset(cx + dir * r * 0.76f, eyeY + r * 0.31f),
                strokeWidth = strokeW * 0.65f,
                cap = StrokeCap.Round
            )
        }
    }

    // Mouth
    val mouthY = eyeY + r * 0.28f
    when {
        isCelebrating -> {
            // Big open joyful munching smile!
            drawArc(
                color = Color(0xFFE05776),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - r * 0.20f, mouthY - r * 0.06f),
                size = Size(r * 0.40f, r * 0.28f)
            )
            drawArc(
                color = palette.outline,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - r * 0.20f, mouthY - r * 0.06f),
                size = Size(r * 0.40f, r * 0.28f),
                style = Stroke(strokeW * 0.85f)
            )
        }
        mood == CompanionMood.THIRSTY -> {
            // Tiny 'o' thirsty mouth
            drawCircle(
                color = palette.outline,
                radius = r * 0.07f,
                center = Offset(cx, mouthY + r * 0.05f),
                style = Stroke(strokeW * 0.85f)
            )
        }
        else -> {
            // Cute smiling curve
            val smile = Path().apply {
                moveTo(cx - r * 0.17f, mouthY + r * 0.02f)
                quadraticTo(cx, mouthY + r * 0.18f, cx + r * 0.17f, mouthY + r * 0.02f)
            }
            drawPath(smile, color = palette.outline, style = Stroke(strokeW, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawAccessory(
    accessoryId: String,
    palette: CharacterColorPalette,
    cx: Float,
    cy: Float,
    r: Float,
    strokeW: Float,
    breath: Float
) {
    val headTopY = cy - r * 0.95f
    when (accessoryId) {
        "sprout_leaf" -> {
            val stem = Path().apply {
                moveTo(cx, headTopY + r * 0.04f)
                quadraticTo(cx + r * 0.05f, headTopY - r * 0.18f, cx + sin(breath) * 3f, headTopY - r * 0.30f)
            }
            drawPath(stem, color = Color(0xFF2D8A56), style = Stroke(strokeW * 1.1f, cap = StrokeCap.Round))
            drawOval(
                color = Color(0xFF4CC47B),
                topLeft = Offset(cx - r * 0.28f, headTopY - r * 0.42f),
                size = Size(r * 0.28f, r * 0.16f)
            )
            drawOval(
                color = Color(0xFF39A96B),
                topLeft = Offset(cx + r * 0.01f, headTopY - r * 0.44f),
                size = Size(r * 0.28f, r * 0.16f)
            )
        }
        "dewdrop_ribbon" -> {
            val bowY = headTopY + r * 0.04f
            drawOval(color = Color(0xFFFF6B8B), topLeft = Offset(cx - r * 0.34f, bowY - r * 0.16f), size = Size(r * 0.32f, r * 0.22f))
            drawOval(color = Color(0xFFFF6B8B), topLeft = Offset(cx + r * 0.02f, bowY - r * 0.16f), size = Size(r * 0.32f, r * 0.22f))
            drawCircle(color = Color(0xFFFFD166), radius = r * 0.10f, center = Offset(cx, bowY - r * 0.05f))
        }
        "lily_crown", "royal_crest" -> {
            val crownPath = Path().apply {
                moveTo(cx - r * 0.34f, headTopY + r * 0.04f)
                lineTo(cx - r * 0.42f, headTopY - r * 0.32f)
                lineTo(cx - r * 0.14f, headTopY - r * 0.14f)
                lineTo(cx, headTopY - r * 0.42f)
                lineTo(cx + r * 0.14f, headTopY - r * 0.14f)
                lineTo(cx + r * 0.42f, headTopY - r * 0.32f)
                lineTo(cx + r * 0.34f, headTopY + r * 0.04f)
                close()
            }
            drawPath(crownPath, color = Color(0xFFFFCA3A))
            drawPath(crownPath, color = Color(0xFF9C6200), style = Stroke(strokeW * 0.85f, join = StrokeJoin.Round))
            drawCircle(color = Color(0xFF2EC4B6), radius = r * 0.065f, center = Offset(cx, headTopY - r * 0.12f))
        }
        "star_shades" -> {
            val eyeY = cy - r * 0.30f
            drawRoundRect(
                color = Color(0xFF1F2A36),
                topLeft = Offset(cx - r * 0.56f, eyeY - r * 0.14f),
                size = Size(r * 0.42f, r * 0.26f),
                cornerRadius = CornerRadius(r * 0.10f, r * 0.10f)
            )
            drawRoundRect(
                color = Color(0xFF1F2A36),
                topLeft = Offset(cx + r * 0.14f, eyeY - r * 0.14f),
                size = Size(r * 0.42f, r * 0.26f),
                cornerRadius = CornerRadius(r * 0.10f, r * 0.10f)
            )
            drawLine(
                color = Color(0xFFFFCA3A),
                start = Offset(cx - r * 0.14f, eyeY - r * 0.02f),
                end = Offset(cx + r * 0.14f, eyeY - r * 0.02f),
                strokeWidth = strokeW * 1.1f
            )
        }
        "moss_scarf" -> {
            drawRoundRect(
                color = Color(0xFFE76F51),
                topLeft = Offset(cx - r * 0.72f, cy + r * 0.08f),
                size = Size(r * 1.44f, r * 0.22f),
                cornerRadius = CornerRadius(r * 0.12f, r * 0.12f)
            )
            drawRoundRect(
                color = Color(0xFFF4A261),
                topLeft = Offset(cx + r * 0.24f, cy + r * 0.22f),
                size = Size(r * 0.24f, r * 0.42f),
                cornerRadius = CornerRadius(r * 0.08f, r * 0.08f)
            )
        }
        "aurora_halo" -> {
            drawOval(
                color = Color(0xFFFFD166),
                topLeft = Offset(cx - r * 0.42f, headTopY - r * 0.36f + sin(breath) * 3f),
                size = Size(r * 0.84f, r * 0.18f),
                style = Stroke(width = strokeW * 1.5f)
            )
        }
        "wizard_hat" -> {
            val hatCone = Path().apply {
                moveTo(cx - r * 0.44f, headTopY + r * 0.04f)
                lineTo(cx + r * 0.08f, headTopY - r * 0.72f)
                lineTo(cx + r * 0.44f, headTopY + r * 0.04f)
                close()
            }
            drawPath(hatCone, color = Color(0xFF2858A8))
            drawOval(
                color = Color(0xFF1F4287),
                topLeft = Offset(cx - r * 0.62f, headTopY - r * 0.06f),
                size = Size(r * 1.24f, r * 0.20f)
            )
            drawSparkleStar(Offset(cx, headTopY - r * 0.28f), r * 0.11f, Color(0xFFFFD166))
        }
    }
}

/**
 * Shared cartoon treat renderer used both on the buddy's paw and in the full-screen falling cookie rain!
 */
fun DrawScope.drawCartoonTreat(
    treat: CharacterTreat,
    center: Offset,
    radius: Float,
    rotationDeg: Float = 0f
) {
    if (radius <= 1f) return
    rotate(degrees = rotationDeg, pivot = center) {
        when (treat) {
            CharacterTreat.COOKIE -> {
                // Warm golden-baked chocolate chip cookie!
                drawCircle(color = Color(0xFFD9954E), radius = radius, center = center)
                drawCircle(color = Color(0xFFE7AE6B), radius = radius * 0.86f, center = Offset(center.x - radius * 0.05f, center.y - radius * 0.05f))
                drawCircle(
                    color = Color(0xFF8C5320),
                    radius = radius,
                    center = center,
                    style = Stroke(width = (radius * 0.11f).coerceAtLeast(1.5f))
                )
                // Chocolate chips
                val chipColor = Color(0xFF4A2511)
                val chips = listOf(
                    Offset(-0.36f, -0.28f) to 0.16f,
                    Offset(0.28f, -0.34f) to 0.14f,
                    Offset(0.02f, 0.02f) to 0.17f,
                    Offset(-0.32f, 0.32f) to 0.14f,
                    Offset(0.36f, 0.24f) to 0.15f
                )
                chips.forEach { (rel, chipR) ->
                    drawCircle(
                        color = chipColor,
                        radius = radius * chipR,
                        center = Offset(center.x + rel.x * radius, center.y + rel.y * radius)
                    )
                }
            }
            CharacterTreat.DONUT -> {
                drawCircle(color = Color(0xFFE3A566), radius = radius, center = center)
                drawCircle(color = Color(0xFFFF7AA2), radius = radius * 0.84f, center = center)
                drawCircle(color = Color(0xFFFDFBF7), radius = radius * 0.30f, center = center)
                // Sprinkles
                val sprinkleColors = listOf(Color(0xFFFFD166), Color(0xFF4CC9F0), Color(0xFF80ED99), Color.White)
                sprinkleColors.forEachIndexed { i, col ->
                    val angle = i * 90f + 25f
                    val rad = angle * PI.toFloat() / 180f
                    val sx = center.x + cos(rad) * radius * 0.58f
                    val sy = center.y + sin(rad) * radius * 0.58f
                    drawCircle(color = col, radius = radius * 0.09f, center = Offset(sx, sy))
                }
            }
            CharacterTreat.STRAWBERRY -> {
                val berry = Path().apply {
                    moveTo(center.x, center.y + radius)
                    cubicTo(
                        center.x + radius * 1.05f, center.y + radius * 0.2f,
                        center.x + radius * 0.9f, center.y - radius * 0.85f,
                        center.x, center.y - radius * 0.72f
                    )
                    cubicTo(
                        center.x - radius * 0.9f, center.y - radius * 0.85f,
                        center.x - radius * 1.05f, center.y + radius * 0.2f,
                        center.x, center.y + radius
                    )
                    close()
                }
                drawPath(berry, color = Color(0xFFE63946))
                // Green leaves
                drawOval(color = Color(0xFF2D936C), topLeft = Offset(center.x - radius * 0.45f, center.y - radius * 0.95f), size = Size(radius * 0.9f, radius * 0.34f))
                // Seeds
                listOf(Offset(-0.26f, -0.15f), Offset(0.26f, -0.15f), Offset(0f, 0.25f), Offset(-0.20f, 0.35f), Offset(0.20f, 0.35f)).forEach { rel ->
                    drawCircle(Color(0xFFFFE599), radius = radius * 0.07f, center = Offset(center.x + rel.x * radius, center.y + rel.y * radius))
                }
            }
            CharacterTreat.STARFISH -> {
                drawSparkleStar(center = center, radius = radius, color = Color(0xFFFFCA3A))
                drawSparkleStar(center = center, radius = radius * 0.55f, color = Color(0xFFFFF3B0))
            }
        }
    }
}

private fun DrawScope.drawSparkleStar(center: Offset, radius: Float, color: Color) {
    val path = Path()
    val points = 4
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) radius else radius * 0.38f
        val angle = (i * PI / points).toFloat() - (PI / 2f).toFloat()
        val x = center.x + r * cos(angle)
        val y = center.y + r * sin(angle)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}
