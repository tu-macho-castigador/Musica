package com.prisma.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.prisma.music.ui.theme.LocalAccent

/**
 * Selector de color libre basado en HSV.
 *
 * - Muestra del color.
 * - Tres deslizadores: Tono (0-360), Saturación (0-1), Brillo (0-1).
 * - Campo de texto hex (#RRGGBB) para editar directamente.
 *
 * Usa `android.graphics.Color` (APIs del sistema, siempre disponibles) para
 * las conversiones HSV, y `androidx.compose.ui.graphics.Color` solo para
 * pintar la muestra.
 */
@Composable
fun ColorPickerDialog(
    initialColor: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val initialHsv = remember(initialColor) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(initialColor, hsv)
        hsv
    }
    var hue by remember { mutableStateOf(initialHsv[0]) }
    var saturation by remember { mutableStateOf(initialHsv[1]) }
    var value by remember { mutableStateOf(initialHsv[2]) }
    var hexInput by remember { mutableStateOf(argbToHex(initialColor)) }
    var hexError by remember { mutableStateOf(false) }

    val currentArgb = remember(hue, saturation, value) {
        android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value))
    }
    val accent = LocalAccent.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Elegir color") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                // Muestra
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(currentArgb))
                        .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                )

                Spacer(Modifier.height(12.dp))

                // Tono (0..360)
                Text(
                    text = "Tono",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.7f)
                )
                Slider(
                    value = hue,
                    onValueChange = {
                        hue = it
                        hexInput = argbToHex(
                            android.graphics.Color.HSVToColor(floatArrayOf(it, saturation, value))
                        )
                        hexError = false
                    },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    )
                )

                // Saturación (0..1)
                Text(
                    text = "Saturación",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.7f)
                )
                Slider(
                    value = saturation,
                    onValueChange = {
                        saturation = it
                        hexInput = argbToHex(
                            android.graphics.Color.HSVToColor(floatArrayOf(hue, it, value))
                        )
                        hexError = false
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    )
                )

                // Brillo (0..1)
                Text(
                    text = "Brillo",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.7f)
                )
                Slider(
                    value = value,
                    onValueChange = {
                        value = it
                        hexInput = argbToHex(
                            android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, it))
                        )
                        hexError = false
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    )
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { newVal ->
                        hexInput = newVal
                        val parsed = tryParseHex(newVal)
                        if (parsed != null) {
                            hexError = false
                            val hsv = FloatArray(3)
                            android.graphics.Color.colorToHSV(parsed, hsv)
                            hue = hsv[0]
                            saturation = hsv[1]
                            value = hsv[2]
                        } else {
                            hexError = true
                        }
                    },
                    label = { Text("Hexadecimal (#RRGGBB)") },
                    isError = hexError,
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(currentArgb) }) { Text("Aceptar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

/** Convierte un color ARGB a "#RRGGBB". */
private fun argbToHex(argb: Int): String {
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    return "#%02X%02X%02X".format(r, g, b)
}

/** Acepta "#RRGGBB" o "RRGGBB" (y opcionalmente "AARRGGBB"). Devuelve null si no es válido. */
private fun tryParseHex(text: String): Int? {
    val cleaned = text.trim().removePrefix("#")
    return try {
        when (cleaned.length) {
            6 -> (0xFF000000.toInt() or cleaned.toInt(16))
            8 -> cleaned.toLong(16).toInt()
            else -> null
        }
    } catch (_: Exception) {
        null
    }
}