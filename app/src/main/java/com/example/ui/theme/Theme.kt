package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val LightHydroColorScheme = lightColorScheme(
    primary = HydroTealPrimary,
    onPrimary = HydroOnPrimary,
    primaryContainer = HydroPrimaryContainer,
    onPrimaryContainer = HydroOnPrimaryContainer,
    secondary = HydroAquaSecondary,
    onSecondary = HydroOnSecondary,
    secondaryContainer = HydroSecondaryContainer,
    onSecondaryContainer = HydroOnSecondaryContainer,
    tertiary = HydroHoneyTertiary,
    onTertiary = HydroOnTertiary,
    tertiaryContainer = HydroTertiaryContainer,
    onTertiaryContainer = HydroOnTertiaryContainer,
    background = HydroPaperBackground,
    onBackground = HydroOnBackground,
    surface = HydroPaperSurface,
    onSurface = HydroOnSurface,
    surfaceVariant = HydroSurfaceVariant,
    onSurfaceVariant = HydroOnSurfaceVariant,
    surfaceContainerLowest = HydroSurfaceContainerLowest,
    surfaceContainerLow = HydroSurfaceContainerLow,
    surfaceContainer = HydroSurfaceContainer,
    surfaceContainerHigh = HydroSurfaceContainerHigh,
    surfaceContainerHighest = HydroSurfaceContainerHighest,
    outline = HydroOutline,
    outlineVariant = HydroOutlineVariant,
    error = HydroError,
    onError = HydroOnError,
    errorContainer = HydroErrorContainer,
    onErrorContainer = HydroOnErrorContainer
)

private val DarkHydroColorScheme = darkColorScheme(
    primary = HydroDarkPrimary,
    onPrimary = HydroDarkOnPrimary,
    primaryContainer = HydroDarkPrimaryContainer,
    onPrimaryContainer = HydroDarkOnPrimaryContainer,
    secondary = HydroDarkSecondary,
    onSecondary = HydroDarkOnSecondary,
    secondaryContainer = HydroDarkSecondaryContainer,
    onSecondaryContainer = HydroDarkOnSecondaryContainer,
    tertiary = HydroDarkTertiary,
    onTertiary = HydroDarkOnTertiary,
    tertiaryContainer = HydroDarkTertiaryContainer,
    onTertiaryContainer = HydroDarkOnTertiaryContainer,
    background = HydroDarkBackground,
    onBackground = HydroDarkOnBackground,
    surface = HydroDarkSurface,
    onSurface = HydroDarkOnSurface,
    surfaceVariant = HydroDarkSurfaceVariant,
    onSurfaceVariant = HydroDarkOnSurfaceVariant,
    surfaceContainerLowest = HydroDarkSurfaceContainerLowest,
    surfaceContainerLow = HydroDarkSurfaceContainerLow,
    surfaceContainer = HydroDarkSurfaceContainer,
    surfaceContainerHigh = HydroDarkSurfaceContainerHigh,
    surfaceContainerHighest = HydroDarkSurfaceContainerHighest,
    outline = HydroDarkOutline,
    outlineVariant = HydroDarkOutlineVariant,
    error = HydroDarkError,
    onError = HydroDarkOnError,
    errorContainer = HydroDarkErrorContainer,
    onErrorContainer = HydroDarkOnErrorContainer
)

// Material 3 Expressive generous shape system
val HydroTapShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Immutable
data class HydroExtendedColors(
    val sage: Color,
    val sageContainer: Color,
    val onSageContainer: Color,
    val waterWave: Color,
    val waterFoam: Color,
    val sketchPaper: Color
)

private val LightExtendedColors = HydroExtendedColors(
    sage = HydroSageLight,
    sageContainer = HydroSageContainerLight,
    onSageContainer = HydroOnSageContainerLight,
    waterWave = HydroWaterWaveLight,
    waterFoam = HydroWaterFoamLight,
    sketchPaper = HydroSketchCardBg
)

val LocalHydroExtendedColors = staticCompositionLocalOf { LightExtendedColors }

object HydroTheme {
    val extended: HydroExtendedColors
        @Composable get() = LocalHydroExtendedColors.current
}

@Composable
fun HydroTapTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val useDynamic = dynamicColor && supportsDynamic

    val colorScheme = when {
        useDynamic && darkTheme -> dynamicDarkColorScheme(context)
        useDynamic && !darkTheme -> dynamicLightColorScheme(context)
        darkTheme -> DarkHydroColorScheme
        else -> LightHydroColorScheme
    }

    // Harmonize extended accents with the active wallpaper palette when dynamic color is enabled
    val extended = if (useDynamic) {
        HydroExtendedColors(
            sage = colorScheme.tertiary,
            sageContainer = colorScheme.tertiaryContainer,
            onSageContainer = colorScheme.onTertiaryContainer,
            waterWave = colorScheme.primary,
            waterFoam = colorScheme.primaryContainer,
            sketchPaper = colorScheme.surfaceContainerLow
        )
    } else if (darkTheme) {
        HydroExtendedColors(
            sage = HydroSageDark,
            sageContainer = HydroSageContainerDark,
            onSageContainer = HydroOnSageContainerDark,
            waterWave = HydroWaterWaveDark,
            waterFoam = HydroWaterFoamDark,
            sketchPaper = colorScheme.surfaceContainerLow
        )
    } else {
        LightExtendedColors
    }

    CompositionLocalProvider(LocalHydroExtendedColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HydroTapTypography,
            shapes = HydroTapShapes,
            content = content
        )
    }
}
