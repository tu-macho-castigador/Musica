package com.prisma.music.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.prisma.music.PlayerViewModel
import com.prisma.music.ui.theme.LocalAccent
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(
    vm: PlayerViewModel,
    bottomPadding: Dp,
    onBack: () -> Unit
) {
    val settings = vm.settingsRepo
    val eq = vm.equalizer

    // Al abrir la pantalla intentamos enganchar el ecualizador al audio actual.
    LaunchedEffect(Unit) { vm.ensureEqualizerAttached() }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Volver",
                onClick = onBack,
                size = 44.dp,
                iconSize = 22.dp
            )
            Spacer(Modifier.width(14.dp))
            Text(
                text = "Ecualizador",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        when {
            !eq.attached -> {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Reproduce algo primero para activar el ecualizador.",
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            }
            !eq.supported -> {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Tu dispositivo no soporta ecualizador de sistema.",
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            }
            else -> EqualizerContent(vm, bottomPadding)
        }
    }
}

@Composable
private fun EqualizerContent(vm: PlayerViewModel, bottomPadding: Dp) {
    val settings = vm.settingsRepo
    val eq = vm.equalizer
    val accent = LocalAccent.current

    LazyColumn(
        contentPadding = PaddingValues(bottom = bottomPadding),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "enable") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .glass(RoundedCornerShape(18.dp), strength = 0.7f)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Activar", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Aplica las bandas y el refuerzo de graves",
                        color = Color.White.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(
                    checked = settings.equalizerEnabled,
                    onCheckedChange = { vm.setEqualizerEnabled(it) }
                )
            }
        }

        if (!settings.equalizerEnabled) return@LazyColumn

        if (eq.presetNames.isNotEmpty()) {
            item(key = "presets") {
                PresetDropdown(
                    names = eq.presetNames,
                    selected = settings.equalizerPreset,
                    onSelect = { vm.setEqualizerPreset(it) }
                )
            }
        }

        items(eq.numberOfBands, key = { "band-$it" }) { band ->
            val freq = eq.bandFrequenciesHz.getOrNull(band) ?: 0
            val rangeMin = eq.bandLevelRange[0].toFloat()
            val rangeMax = eq.bandLevelRange[1].toFloat()
            val current = settings.equalizerBands.getOrNull(band)?.toFloat() ?: 0f
            val label = if (freq >= 1000) "${freq / 1000} kHz" else "$freq Hz"

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 3.dp)
                    .glass(RoundedCornerShape(14.dp), strength = 0.6f)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${(current / 100).roundToInt()} dB",
                        color = accent,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Slider(
                    value = current,
                    onValueChange = { vm.setEqualizerBand(band, it.roundToInt().toShort()) },
                    valueRange = rangeMin..rangeMax,
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    )
                )
            }
        }

        item(key = "bass") {
            val current = settings.bassBoost.toFloat()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .glass(RoundedCornerShape(18.dp), strength = 0.7f)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Refuerzo de graves", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Realza las frecuencias bajas",
                            color = Color.White.copy(alpha = 0.6f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text("${(current / 10).roundToInt()}%", color = accent, style = MaterialTheme.typography.bodyMedium)
                }
                Slider(
                    value = current,
                    onValueChange = { vm.setBassBoost(it.roundToInt()) },
                    valueRange = 0f..1000f,
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    )
                )
            }
        }
    }
}

@Composable
private fun PresetDropdown(
    names: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val label = names.getOrNull(selected) ?: "Personalizado"

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .glass(RoundedCornerShape(18.dp), strength = 0.7f)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .then(
                    Modifier.clickableNoIndication { open = true }
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Preajuste", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Perfiles predefinidos del sistema",
                    color = Color.White.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(label, color = LocalAccent.current, style = MaterialTheme.typography.bodyMedium)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            names.forEachIndexed { index, name ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        open = false
                        onSelect(index)
                    }
                )
            }
        }
    }
}