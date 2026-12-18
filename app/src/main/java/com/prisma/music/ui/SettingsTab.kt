package com.prisma.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prisma.music.BuildConfig
import com.prisma.music.PlayerViewModel
import com.prisma.music.data.AccentMode
import com.prisma.music.data.ThemeMode
import com.prisma.music.ui.theme.LocalAccent
import kotlin.math.roundToInt

@Composable
fun SettingsTab(
    vm: PlayerViewModel,
    bottomPadding: Dp,
    onOpenFolders: () -> Unit,
    onOpenEqualizer: () -> Unit
) {
    val settings = vm.settingsRepo
    var showResetDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomPadding, top = 8.dp)
    ) {
        item(key = "title") {
            Text(
                text = "Ajustes",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }

        // ---- APARIENCIA ----
        item(key = "h_ap") { SettingsSectionHeader("Apariencia") }
        item(key = "theme") {
            SettingsDropdownRow(
                title = "Tema",
                subtitle = "Cambia el fondo base",
                options = listOf("Oscuro" to ThemeMode.DARK, "Negro AMOLED" to ThemeMode.AMOLED),
                selected = settings.theme,
                onSelect = { settings.setTheme(it) }
            )
        }
        item(key = "accent_mode") {
            SettingsDropdownRow(
                title = "Color de acento",
                subtitle = "Automático (de la portada) o fijo",
                options = listOf("Automático" to AccentMode.AUTO, "Fijo" to AccentMode.FIXED),
                selected = settings.accentMode,
                onSelect = { settings.setAccentMode(it) }
            )
        }
        if (settings.accentMode == AccentMode.FIXED) {
            item(key = "accent_color") {
                ColorPickerRow(
                    selected = settings.fixedAccentColor,
                    onSelect = { settings.setFixedAccentColor(it) }
                )
            }
        }
        item(key = "glass") {
            SettingsSliderRow(
                title = "Intensidad del cristal",
                subtitle = "Opacidad y brillo del vidrio",
                value = settings.glassIntensity,
                range = 0.4f..2.0f,
                onChange = { settings.setGlassIntensity(it) },
                formatValue = { "%.1f".format(it) }
            )
        }
        item(key = "reduce") {
            SettingsSwitchRow(
                title = "Reducir animaciones",
                subtitle = "Transiciones instantáneas",
                checked = settings.reduceAnimations,
                onChange = { settings.setReduceAnimations(it) }
            )
        }

        // ---- REPRODUCCIÓN ----
        item(key = "h_rep") { SettingsSectionHeader("Reproducción") }
        item(key = "fade") {
            SettingsSliderRow(
                title = "Fundido al cambiar de canción",
                subtitle = "Baja y sube el volumen al final e inicio",
                value = settings.fadeSeconds.toFloat(),
                range = 0f..10f,
                onChange = { settings.setFadeSeconds(it.roundToInt()) },
                formatValue = { "${it.roundToInt()} s" }
            )
        }
        item(key = "restore") {
            SettingsSwitchRow(
                title = "Reanudar al abrir la app",
                subtitle = "Deja la última canción en pausa al arrancar",
                checked = settings.restoreSession,
                onChange = { settings.setRestoreSession(it) }
            )
        }
        item(key = "skip") {
            SettingsSwitchRow(
                title = "Saltar silencios",
                subtitle = "Salta los tramos sin sonido",
                checked = settings.skipSilence,
                onChange = {
                    settings.setSkipSilence(it)
                    vm.applyPlaybackSettings()
                }
            )
        }
        item(key = "speed") {
            SettingsDropdownRow(
                title = "Velocidad predeterminada",
                subtitle = "0.5x a 2.0x",
                options = listOf(
                    "0.50x" to 0.5f,
                    "0.75x" to 0.75f,
                    "1.00x" to 1.0f,
                    "1.25x" to 1.25f,
                    "1.50x" to 1.5f,
                    "2.00x" to 2.0f
                ),
                selected = settings.playbackSpeed,
                onSelect = {
                    settings.setPlaybackSpeed(it)
                    vm.applyPlaybackSettings()
                }
            )
        }
        item(key = "unplug") {
            SettingsSwitchRow(
                title = "Pausar al desconectar auriculares",
                subtitle = "Pausa cuando se desconecta la salida",
                checked = settings.pauseOnUnplug,
                onChange = { settings.setPauseOnUnplug(it) }
            )
        }

        // ---- ECUALIZADOR ----
        item(key = "h_eq") { SettingsSectionHeader("Ecualizador") }
        item(key = "eq_open") {
            SettingsClickRow(
                title = "Ecualizador",
                subtitle = "Bandas, preajustes y refuerzo de graves",
                onClick = onOpenEqualizer
            )
        }

        // ---- TEMPORIZADOR ----
        item(key = "h_timer") { SettingsSectionHeader("Temporizador de sueño") }
        item(key = "timer") { SleepTimerSection(vm) }

        // ---- BIBLIOTECA ----
        item(key = "h_bib") { SettingsSectionHeader("Biblioteca") }
        item(key = "folders") {
            SettingsClickRow(
                title = "Carpetas",
                subtitle = "Elige qué carpetas mostrar",
                onClick = onOpenFolders
            )
        }
        item(key = "min_dur") {
            SettingsDropdownRow(
                title = "Duración mínima",
                subtitle = "Ignora pistas más cortas que esto",
                options = listOf(
                    "0 s (todo)" to 0,
                    "15 s" to 15,
                    "30 s" to 30,
                    "60 s" to 60
                ),
                selected = settings.minDurationSeconds,
                onSelect = {
                    settings.setMinDurationSeconds(it)
                    vm.rescanLibrary()
                }
            )
        }
        item(key = "def_sort") {
            SettingsDropdownRow(
                title = "Orden predeterminado",
                subtitle = "Orden inicial de Canciones",
                options = listOf(
                    "Título" to "title",
                    "Artista" to "artist",
                    "Álbum" to "album",
                    "Fecha agregada" to "date_added",
                    "Duración" to "duration"
                ),
                selected = settings.defaultSort,
                onSelect = { settings.setDefaultSort(it) }
            )
        }
        item(key = "rescan") {
            SettingsClickRow(
                title = "Volver a escanear",
                subtitle = "Actualiza la biblioteca",
                onClick = { vm.rescanLibrary() }
            )
        }
        item(key = "clear_art") {
            SettingsClickRow(
                title = "Limpiar caché de portadas",
                subtitle = "Libera memoria de imágenes",
                onClick = { ArtworkLoader.clear() }
            )
        }

        // ---- ACERCA DE ----
        item(key = "h_about") { SettingsSectionHeader("Acerca de") }
        item(key = "about") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp)
                    .glass(RoundedCornerShape(14.dp), strength = 0.7f)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Prisma ${BuildConfig.VERSION_NAME}",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Inspirada en BitChord; código propio bajo licencia MIT.",
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Librerías: AndroidX (Apache 2.0), Media3 (Apache 2.0), " +
                        "Kotlin (Apache 2.0), Compose (Apache 2.0).",
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "github.com/tu-macho-castigador/Musica",
                    color = LocalAccent.current,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        item(key = "reset") {
            SettingsClickRow(
                title = "Restablecer ajustes",
                subtitle = "Vuelve todo a los valores por defecto",
                onClick = { showResetDialog = true }
            )
        }
        item(key = "spacer") { Spacer(Modifier.height(24.dp)) }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Restablecer ajustes") },
            text = { Text("¿Seguro? Se perderán tus preferencias de apariencia y reproducción.") },
            confirmButton = {
                TextButton(onClick = {
                    showResetDialog = false
                    vm.resetAllSettings()
                }) { Text("Restablecer") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

// ---- Helpers de UI de Ajustes ----

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = LocalAccent.current,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .glass(RoundedCornerShape(14.dp), strength = 0.7f)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                color = Color.White.copy(alpha = 0.6f),
                style = MaterialTheme.typography.bodySmall
            )
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SettingsClickRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .glass(RoundedCornerShape(14.dp), strength = 0.7f)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                color = Color.White.copy(alpha = 0.6f),
                style = MaterialTheme.typography.bodySmall
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.5f)
        )
    }
}

@Composable
private fun <T> SettingsDropdownRow(
    title: String,
    subtitle: String,
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.second == selected }?.first ?: ""
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp)
                .glass(RoundedCornerShape(14.dp), strength = 0.7f)
                .clickable { open = true }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                Text(
                    subtitle,
                    color = Color.White.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                selectedLabel,
                color = LocalAccent.current,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (label, value) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        open = false
                        onSelect(value)
                    }
                )
            }
        }
    }
}

@Composable
private fun SettingsSliderRow(
    title: String,
    subtitle: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    formatValue: (Float) -> String = { "%.2f".format(it) }
) {
    val accent = LocalAccent.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .glass(RoundedCornerShape(14.dp), strength = 0.7f)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                Text(
                    subtitle,
                    color = Color.White.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(formatValue(value), color = accent, style = MaterialTheme.typography.bodyMedium)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
            )
        )
    }
}

@Composable
private fun ColorPickerRow(
    selected: Int,
    onSelect: (Int) -> Unit
) {
    val colors = listOf(
        0xFF8E7CF3.toInt(),
        0xFF5B8DEF.toInt(),
        0xFF4CAF7A.toInt(),
        0xFFFF8C42.toInt(),
        0xFFE85D75.toInt(),
        0xFFFFC94D.toInt(),
        0xFF4DDBDB.toInt(),
        0xFFB388FF.toInt()
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        colors.forEach { color ->
            val isSelected = color == selected
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(color))
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.3f),
                        shape = CircleShape
                    )
                    .clickable { onSelect(color) }
            )
        }
    }
}

@Composable
private fun SleepTimerSection(vm: PlayerViewModel) {
    val remaining = vm.sleepTimerRemainingMs
    val atEnd = vm.sleepTimerAtEndOfTrack
    val accent = LocalAccent.current
    val minutes = listOf(5, 10, 15, 30, 45, 60)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .glass(RoundedCornerShape(14.dp), strength = 0.7f)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (remaining != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Se detiene en ${formatTime(remaining)}",
                    color = accent,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { vm.clearSleepTimer() }) {
                    Text("Quitar", color = Color.White.copy(alpha = 0.7f))
                }
            }
        } else if (atEnd) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Se detiene al final de la canción",
                    color = accent,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { vm.clearSleepTimer() }) {
                    Text("Quitar", color = Color.White.copy(alpha = 0.7f))
                }
            }
        } else {
            Text(
                text = "Elige un tiempo:",
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            minutes.forEach { m ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .glass(RoundedCornerShape(10.dp), strength = 0.6f)
                        .clickable { vm.setSleepTimerMinutes(m) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${m}m",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glass(RoundedCornerShape(10.dp), strength = 0.6f)
                .clickable { vm.setSleepTimerEndOfTrack() }
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Al terminar la canción",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}