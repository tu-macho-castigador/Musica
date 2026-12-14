package com.prisma.music.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

val DefaultAccent = Color(0xFF8E7CF3)
val DefaultAccentDark = Color(0xFF241B4A)

/** Color principal sacado de la portada de la canción que suena. */
val LocalAccent = compositionLocalOf { DefaultAccent }

/** Versión oscura del color de la portada, para fondos. */
val LocalAccentDark = compositionLocalOf { DefaultAccentDark }

@Composable
fun PrismaTheme(
    accent: Color,
    accentDark: Color,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val animatedAccent by animateColorAsState(accent, tween(700), label = "accent")
    val animatedDark by animateColorAsState(accentDark, tween(700), label = "accentDark")

    val scheme = dynamicDarkColorScheme(context).copy(
        primary = animatedAccent,
        onPrimary = Color.Black,
        primaryContainer = animatedDark,
        surface = Color(0xFF0B0B12),
        background = Color(0xFF0B0B12)
    )

    CompositionLocalProvider(
        LocalAccent provides animatedAccent,
        LocalAccentDark provides animatedDark
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
