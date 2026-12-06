package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.IslandDesignStyle
import com.example.model.IslandPalette
import com.example.model.ThemeMode

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

data class AdaptiveIslandSurfaceTokens(
    val containerTop: Color,
    val containerBottom: Color,
    val borderTop: Color,
    val borderBottom: Color,
    val accent: Color,
    val secondaryAccent: Color,
    val chipSurface: Color,
    val onContainer: Color,
    val onContainerMuted: Color,
    val onAccent: Color,
    val expandedCornerDp: Dp,
    val borderWidthDp: Dp,
    val elevationDp: Dp,
    val showLiquidHighlight: Boolean,
    val showAtomicDividerBadge: Boolean
)

@Composable
fun resolveAdaptiveIslandTokens(
    designStyle: IslandDesignStyle,
    palette: IslandPalette,
    isDark: Boolean
): AdaptiveIslandSurfaceTokens {
    val dynamicScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val ctx = LocalContext.current
        if (isDark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    } else null

    val (accent, secondary) = when (palette) {
        IslandPalette.HYPER_SKY -> if (isDark) Color(0xFF38BDF8) to Color(0xFF818CF8) else HyperSkyPrimary to Color(0xFF3B82F6)
        IslandPalette.MATERIAL_YOU -> {
            val p = dynamicScheme?.primary ?: HyperSkyPrimary
            val t = dynamicScheme?.tertiary ?: AquaGlassPrimary
            p to t
        }
        IslandPalette.AQUA_GLASS -> if (isDark) AquaGlassAccent to Color(0xFF38BDF8) else AquaGlassPrimary to Color(0xFF0284C7)
        IslandPalette.ATOMIC_CORAL -> if (isDark) AtomicCoralAccent to Color(0xFFFBBF24) else AtomicCoralPrimary to Color(0xFFF97316)
        IslandPalette.EXPRESSIVE_VIOLET -> if (isDark) ExpressiveVioletAccent to Color(0xFF60A5FA) else ExpressiveVioletPrimary to Color(0xFF2563EB)
        IslandPalette.JADE_MIST -> if (isDark) JadeMistAccent to AquaGlassAccent else JadeMistPrimary to AquaGlassPrimary
        IslandPalette.SOLAR_AMBER -> if (isDark) SolarAmberAccent to Color(0xFFFB923C) else SolarAmberPrimary to Color(0xFFEA580C)
    }

    // All 4 OEM/Expressive styles strictly avoid pure black (#000000 / #040507)
    // and adapt smoothly between luminous frosted light surfaces and elevated frosted slate dark surfaces.
    return when (designStyle) {
        IslandDesignStyle.HYPER_OS_FROSTED -> {
            val top = if (isDark) {
                lerp(Color(0xFF212D40), accent, 0.10f).copy(alpha = 0.94f)
            } else {
                lerp(Color(0xFFF7FAFF), accent, 0.05f).copy(alpha = 0.95f)
            }
            val bottom = if (isDark) {
                lerp(Color(0xFF172030), secondary, 0.08f).copy(alpha = 0.94f)
            } else {
                lerp(Color(0xFFE9F1FB), secondary, 0.06f).copy(alpha = 0.95f)
            }
            AdaptiveIslandSurfaceTokens(
                containerTop = top,
                containerBottom = bottom,
                borderTop = if (isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.90f),
                borderBottom = accent.copy(alpha = if (isDark) 0.34f else 0.28f),
                accent = accent,
                secondaryAccent = secondary,
                chipSurface = if (isDark) Color.White.copy(alpha = 0.10f) else accent.copy(alpha = 0.11f),
                onContainer = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                onContainerMuted = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
                onAccent = if (isDark) Color(0xFF082032) else Color.White,
                expandedCornerDp = 28.dp,
                borderWidthDp = 1.dp,
                elevationDp = 12.dp,
                showLiquidHighlight = false,
                showAtomicDividerBadge = false
            )
        }

        IslandDesignStyle.COLOR_OS_AQUA -> {
            val top = if (isDark) {
                lerp(Color(0xFF1A2E3B), accent, 0.18f).copy(alpha = 0.92f)
            } else {
                lerp(Color(0xFFF0FDFA), accent, 0.09f).copy(alpha = 0.94f)
            }
            val bottom = if (isDark) {
                lerp(Color(0xFF152536), secondary, 0.16f).copy(alpha = 0.92f)
            } else {
                lerp(Color(0xFFE0F2FE), secondary, 0.10f).copy(alpha = 0.94f)
            }
            AdaptiveIslandSurfaceTokens(
                containerTop = top,
                containerBottom = bottom,
                borderTop = accent.copy(alpha = if (isDark) 0.55f else 0.45f),
                borderBottom = secondary.copy(alpha = if (isDark) 0.40f else 0.30f),
                accent = accent,
                secondaryAccent = secondary,
                chipSurface = accent.copy(alpha = if (isDark) 0.18f else 0.14f),
                onContainer = if (isDark) Color(0xFFF0FDFA) else Color(0xFF0C2434),
                onContainerMuted = if (isDark) Color(0xFFBAE6FD) else Color(0xFF335C73),
                onAccent = if (isDark) Color(0xFF06202B) else Color.White,
                expandedCornerDp = 32.dp,
                borderWidthDp = 1.25.dp,
                elevationDp = 14.dp,
                showLiquidHighlight = true,
                showAtomicDividerBadge = false
            )
        }

        IslandDesignStyle.ORIGIN_OS_ATOMIC -> {
            val top = if (isDark) {
                Color(0xFF232938).copy(alpha = 0.96f)
            } else {
                Color(0xFFFCFDFE).copy(alpha = 0.97f)
            }
            val bottom = if (isDark) {
                Color(0xFF1C2230).copy(alpha = 0.96f)
            } else {
                Color(0xFFF2F5FA).copy(alpha = 0.97f)
            }
            AdaptiveIslandSurfaceTokens(
                containerTop = top,
                containerBottom = bottom,
                borderTop = if (isDark) Color(0xFF475569).copy(alpha = 0.65f) else Color(0xFFCBD5E1),
                borderBottom = accent.copy(alpha = 0.42f),
                accent = accent,
                secondaryAccent = secondary,
                chipSurface = if (isDark) Color(0xFF313A4F) else Color(0xFFE8EEF7),
                onContainer = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                onContainerMuted = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569),
                onAccent = if (isDark) Color(0xFF0B1320) else Color.White,
                expandedCornerDp = 24.dp,
                borderWidthDp = 1.15.dp,
                elevationDp = 10.dp,
                showLiquidHighlight = false,
                showAtomicDividerBadge = true
            )
        }

        IslandDesignStyle.MATERIAL_3_EXPRESSIVE -> {
            val tonalBase = dynamicScheme?.surfaceContainerHigh ?: if (isDark) Color(0xFF252B3B) else Color(0xFFE7EEF9)
            val tonalAccent = dynamicScheme?.primaryContainer ?: accent.copy(alpha = if (isDark) 0.28f else 0.18f)
            val top = lerp(tonalBase, tonalAccent, 0.35f).copy(alpha = 0.96f)
            val bottom = lerp(tonalBase, secondary, if (isDark) 0.14f else 0.08f).copy(alpha = 0.96f)
            AdaptiveIslandSurfaceTokens(
                containerTop = top,
                containerBottom = bottom,
                borderTop = accent.copy(alpha = if (isDark) 0.48f else 0.38f),
                borderBottom = secondary.copy(alpha = if (isDark) 0.30f else 0.24f),
                accent = accent,
                secondaryAccent = secondary,
                chipSurface = dynamicScheme?.secondaryContainer ?: accent.copy(alpha = if (isDark) 0.24f else 0.16f),
                onContainer = dynamicScheme?.onSurface ?: if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A),
                onContainerMuted = dynamicScheme?.onSurfaceVariant ?: if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
                onAccent = dynamicScheme?.onPrimary ?: if (isDark) Color(0xFF082032) else Color.White,
                expandedCornerDp = 30.dp,
                borderWidthDp = 1.2.dp,
                elevationDp = 12.dp,
                showLiquidHighlight = true,
                showAtomicDividerBadge = false
            )
        }
    }
}

private fun studioLightScheme(accent: Color, secondary: Color): ColorScheme = lightColorScheme(
    primary = accent,
    onPrimary = Color.White,
    primaryContainer = accent.copy(alpha = 0.14f),
    onPrimaryContainer = StudioOnSurfaceLight,
    secondary = secondary,
    onSecondary = Color.White,
    secondaryContainer = secondary.copy(alpha = 0.14f),
    onSecondaryContainer = StudioOnSurfaceLight,
    tertiary = AtomicCoralPrimary,
    background = StudioBgLight,
    onBackground = StudioOnSurfaceLight,
    surface = StudioSurfaceLight,
    onSurface = StudioOnSurfaceLight,
    surfaceVariant = StudioSurfaceHighLight,
    onSurfaceVariant = StudioOnSurfaceMutedLight,
    surfaceContainerLow = StudioSurfaceLowLight,
    surfaceContainer = StudioSurfaceLight,
    surfaceContainerHigh = StudioSurfaceHighLight,
    outline = Color(0xFFCBD8EB),
    outlineVariant = Color(0xFFE0E9F5)
)

private fun studioDarkScheme(accent: Color, secondary: Color): ColorScheme = darkColorScheme(
    primary = accent,
    onPrimary = Color(0xFF071B2C),
    primaryContainer = accent.copy(alpha = 0.24f),
    onPrimaryContainer = StudioOnSurfaceDark,
    secondary = secondary,
    onSecondary = Color(0xFF071B2C),
    secondaryContainer = secondary.copy(alpha = 0.22f),
    onSecondaryContainer = StudioOnSurfaceDark,
    tertiary = AtomicCoralAccent,
    background = StudioBgDark,
    onBackground = StudioOnSurfaceDark,
    surface = StudioSurfaceDark,
    onSurface = StudioOnSurfaceDark,
    surfaceVariant = StudioSurfaceHighDark,
    onSurfaceVariant = StudioOnSurfaceMutedDark,
    surfaceContainerLow = StudioSurfaceLowDark,
    surfaceContainer = StudioSurfaceDark,
    surfaceContainerHigh = StudioSurfaceHighDark,
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF263245)
)

@Composable
fun ExpressiveIslandTheme(
    palette: IslandPalette = IslandPalette.HYPER_SKY,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val colorScheme = when {
        palette == IslandPalette.MATERIAL_YOU && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> {
            val (accent, secondary) = when (palette) {
                IslandPalette.HYPER_SKY -> if (darkTheme) HyperSkyAccent to Color(0xFF818CF8) else HyperSkyPrimary to Color(0xFF2563EB)
                IslandPalette.MATERIAL_YOU -> if (darkTheme) HyperSkyAccent to AquaGlassAccent else HyperSkyPrimary to AquaGlassPrimary
                IslandPalette.AQUA_GLASS -> if (darkTheme) AquaGlassAccent to HyperSkyAccent else AquaGlassPrimary to HyperSkyPrimary
                IslandPalette.ATOMIC_CORAL -> if (darkTheme) AtomicCoralAccent to SolarAmberAccent else AtomicCoralPrimary to SolarAmberPrimary
                IslandPalette.EXPRESSIVE_VIOLET -> if (darkTheme) ExpressiveVioletAccent to Color(0xFF60A5FA) else ExpressiveVioletPrimary to Color(0xFF2563EB)
                IslandPalette.JADE_MIST -> if (darkTheme) JadeMistAccent to AquaGlassAccent else JadeMistPrimary to AquaGlassPrimary
                IslandPalette.SOLAR_AMBER -> if (darkTheme) SolarAmberAccent to Color(0xFFFB923C) else SolarAmberPrimary to Color(0xFFEA580C)
            }
            if (darkTheme) studioDarkScheme(accent, secondary) else studioLightScheme(accent, secondary)
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
