package com.prisma.music.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import com.prisma.music.data.AccentMode
import com.prisma.music.data.GlassStyle
import com.prisma.music.data.GlassTintMode
import com.prisma.music.data.SettingsRepository
import com.prisma.music.data.ThemeMode

val DefaultAccent = Color(0xFF8E7CF3)
val DefaultAccentDark = Color(0xFF241B4A)

/** Color principal sacado de la portada (o fijo si así se elige). */
val LocalAccent = compositionLocalOf { DefaultAccent }

/** Versión oscura del color de la portada, para fondos. */
val LocalAccentDark = compositionLocalOf { DefaultAccentDark }

/** Color de fondo base: 0xFF0B0B12 en oscuro, Color.Black en AMOLED. */
val LocalBackgroundColor = compositionLocalOf { Color(0xFF0B0B12) }

/** True si el tema es AMOLED (fondo negro puro, sin degradado). */
val LocalIsAmoled = compositionLocalOf { false }

/** Multiplicador de la intensidad del cristal (compat). */
val LocalGlassIntensity = compositionLocalOf { 1f }

/** True si el usuario pidió reducir animaciones (incluye Modo rendimiento). */
val LocalReduceAnimations = compositionLocalOf { false }

/**
 * Conjunto completo de parámetros del cristal, para `Modifier.glass`.
 * Se provee desde [PrismaTheme].
 */
data class GlassSettings(
    val tint: Color,
    val base: Color,
    val intensity: Float,
    val borderGlow: Float,
    val simplified: Boolean
)

val LocalGlassSettings = compositionLocalOf {
    GlassSettings(
        tint = Color.White,
        base = Color(0x5C101018),
        intensity = 1f,
        borderGlow = 0.55f,
        simplified = false
    )
}

@Composable
fun PrismaTheme(
    accent: Color,
    accentDark: Color,
    themeMode: ThemeMode = ThemeMode.DARK,
    accentMode: AccentMode = AccentMode.AUTO,
    fixedAccentColor: Int = SettingsRepository.DEFAULT_ACCENT_ARGB,
    glassIntensity: Float = 1f,
    reduceAnimations: Boolean = false,
    fontId: String = "sistema",
    glassTintMode: GlassTintMode = GlassTintMode.WHITE,
    glassTintColor: Int = SettingsRepository.DEFAULT_GLASS_TINT_ARGB,
    glassStyle: GlassStyle = GlassStyle.SMOKED,
    glassBorderGlow: Float = 0.55f,
    performanceMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    // Un color fijo muy oscuro se aclara para que se vea sobre el fondo negro.
    val fixedColor = Color(fixedAccentColor)
    val effectiveAccent = when {
        accentMode != AccentMode.FIXED -> accent
        fixedColor.luminance() < 0.2f -> lerp(fixedColor, Color.White, 0.45f)
        else -> fixedColor
    }
    val bgColor = if (themeMode == ThemeMode.AMOLED) Color.Black else Color(0xFF0B0B12)
    val effectiveReduceAnimations = reduceAnimations || performanceMode

    val spec: AnimationSpec<Color> =
        if (effectiveReduceAnimations) snap() else tween(700)
    val animatedAccent by animateColorAsState(effectiveAccent, spec, label = "accent")
    val animatedDark by animateColorAsState(accentDark, spec, label = "accentDark")

    // Se calcula solo al cambiar de fuente (no en cada fotograma de la animación de color).
    val typography = remember(fontId) { appTypography(AppFonts.byId(fontId).family) }
    val systemScheme = remember(context) { dynamicDarkColorScheme(context) }

    val scheme = systemScheme.copy(
        primary = animatedAccent,
        onPrimary = if (animatedAccent.luminance() > 0.4f) Color.Black else Color.White,
        primaryContainer = animatedDark,
        surface = bgColor,
        background = bgColor
    )

    val glassTint: Color = when (glassTintMode) {
        GlassTintMode.WHITE -> Color.White
        GlassTintMode.ACCENT -> animatedAccent
        GlassTintMode.CUSTOM -> Color(glassTintColor)
    }
    val glassBase: Color = when (glassStyle) {
        GlassStyle.SMOKED -> Color(0x5C101018)
        GlassStyle.CLEAR -> Color(0x14000000)
    }
    val glassSettings = GlassSettings(
        tint = glassTint,
        base = glassBase,
        intensity = glassIntensity,
        borderGlow = glassBorderGlow,
        simplified = performanceMode
    )

    CompositionLocalProvider(
        LocalAccent provides animatedAccent,
        LocalAccentDark provides animatedDark,
        LocalBackgroundColor provides bgColor,
        LocalIsAmoled provides (themeMode == ThemeMode.AMOLED),
        LocalGlassIntensity provides glassIntensity,
        LocalReduceAnimations provides effectiveReduceAnimations,
        LocalGlassSettings provides glassSettings
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            content = content
        )
    }
}