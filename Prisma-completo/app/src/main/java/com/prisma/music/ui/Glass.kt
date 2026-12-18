package com.prisma.music.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.prisma.music.ui.theme.LocalAccent
import com.prisma.music.ui.theme.LocalAccentDark
import com.prisma.music.ui.theme.LocalBackgroundColor
import com.prisma.music.ui.theme.LocalGlassIntensity
import com.prisma.music.ui.theme.LocalIsAmoled

/**
 * Efecto "cristal líquido": fondo translúcido con un degradado de brillo
 * y un borde de luz. La intensidad se multiplica por el ajuste global
 * `LocalGlassIntensity` (Ajustes > Apariencia).
 */
@Composable
fun Modifier.glass(
    shape: Shape,
    tint: Color = Color.White,
    base: Color = Color(0x5C101018),
    strength: Float = 1f
): Modifier {
    val intensity = LocalGlassIntensity.current
    val effective = (strength * intensity).coerceIn(0.2f, 3f)
    return this
        .clip(shape)
        .background(base)
        .background(
            Brush.verticalGradient(
                listOf(
                    tint.copy(alpha = (0.20f * effective).coerceAtMost(0.9f)),
                    tint.copy(alpha = (0.06f * effective).coerceAtMost(0.9f))
                )
            )
        )
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.55f),
                    Color.White.copy(alpha = 0.06f),
                    Color.White.copy(alpha = 0.28f)
                )
            ),
            shape = shape
        )
}

/** Pequeño "rebote" al tocar, como los botones de iPhone. */
@Composable
fun Modifier.pressScale(source: MutableInteractionSource, pressed: Float = 0.9f): Modifier {
    val isPressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressed else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "pressScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Texto negro o blanco según qué tan claro es el color de fondo. */
fun Color.onColor(): Color = if (luminance() > 0.4f) Color.Black else Color.White

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
    active: Boolean = false
) {
    val source = remember { MutableInteractionSource() }
    val accent = LocalAccent.current
    Box(
        modifier = modifier
            .size(size)
            .pressScale(source)
            .glass(
                shape = CircleShape,
                tint = if (active) accent else Color.White,
                strength = if (active) 1.8f else 1f
            )
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun GlassPillButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    val source = remember { MutableInteractionSource() }
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(50)
    val contentColor = if (filled) accent.onColor() else Color.White
    Row(
        modifier = modifier
            .pressScale(source, 0.95f)
            .then(
                if (filled) Modifier.clip(shape).background(accent)
                else Modifier.glass(shape)
            )
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = contentColor)
        Spacer(Modifier.width(8.dp))
        Text(text, color = contentColor, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Fondo de toda la app: degradado oscuro teñido con el color de la portada
 * en tema oscuro; negro puro en AMOLED.
 */
@Composable
fun AppBackground(modifier: Modifier = Modifier) {
    val isAmoled = LocalIsAmoled.current
    val bg = LocalBackgroundColor.current
    if (isAmoled) {
        Box(modifier = modifier.background(Color.Black))
    } else {
        val dark = LocalAccentDark.current
        Box(
            modifier = modifier.background(
                Brush.verticalGradient(
                    listOf(dark.copy(alpha = 0.85f), bg, Color(0xFF07070C))
                )
            )
        )
    }
}

/** Clic sin la onda gris de Material (se usa en filas y selectores con aspecto de cristal). */
@Composable
fun Modifier.clickableNoIndication(onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return this.clickable(interactionSource = source, indication = null, onClick = onClick)
}
