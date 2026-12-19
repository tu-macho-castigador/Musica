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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.prisma.music.data.AccentMode
import com.prisma.music.data.ThemeMode

val DefaultAccent = Color(0xFF8E7CF3)
val DefaultAccentDark = Color(0xFF241B4A)

/** Color principal sacado de la portada de la canción que suena (o fijo si así se elige). */
val LocalAccent = compositionLocalOf { DefaultAccent }

/** Versión oscura del color de la portada, para fondos. */
val LocalAccentDark = compositionLocalOf { DefaultAccentDark }

/** Color de fondo base: 0xFF0B0B12 en oscuro, Color.Black en AMOLED. */
val LocalBackgroundColor = compositionLocalOf { Color(0xFF0B0B12) }

/** True si el tema es AMOLED (fondo negro puro, sin degradado). */
val LocalIsAmoled = compositionLocalOf { false }

/** Multiplicador de la intensidad del efecto cristal. */
val LocalGlassIntensity = compositionLocalOf { 1f }

/** True si el usuario pidió reducir animaciones. */
val LocalReduceAnimations = compositionLocalOf { false }

@Composable
fun PrismaTheme(
    accent: Color,
    accentDark: Color,
    themeMode: ThemeMode = ThemeMode.DARK,
    accentMode: AccentMode = AccentMode.AUTO,
    fixedAccentColor: Int = 0xFF8E7CF3.toInt(),
    glassIntensity: Float = 1f,
    reduceAnimations: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val effectiveAccent =
        if (accentMode == AccentMode.FIXED) Color(fixedAccentColor) else accent
    val bgColor = if (themeMode == ThemeMode.AMOLED) Color.Black else Color(0xFF0B0B12)

    val spec: AnimationSpec<Color> =
        if (reduceAnimations) snap() else tween(700)
    val animatedAccent by animateColorAsState(effectiveAccent, spec, label = "accent")
    val animatedDark by animateColorAsState(accentDark, spec, label = "accentDark")

    val scheme = dynamicDarkColorScheme(context).copy(
        primary = animatedAccent,
        onPrimary = Color.Black,
        primaryContainer = animatedDark,
        surface = bgColor,
        background = bgColor
    )

    CompositionLocalProvider(
        LocalAccent provides animatedAccent,
        LocalAccentDark provides animatedDark,
        LocalBackgroundColor provides bgColor,
        LocalIsAmoled provides (themeMode == ThemeMode.AMOLED),
        LocalGlassIntensity provides glassIntensity,
        LocalReduceAnimations provides reduceAnimations
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
