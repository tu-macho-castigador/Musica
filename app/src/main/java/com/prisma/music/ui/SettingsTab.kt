package com.prisma.music.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import com.prisma.music.BuildConfig
import com.prisma.music.PlayerViewModel
import com.prisma.music.data.AccentMode
import com.prisma.music.data.GlassStyle
import com.prisma.music.data.GlassTintMode
import com.prisma.music.data.ThemeMode
import com.prisma.music.ui.theme.AppFonts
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
    val context = LocalContext.current
    var showResetDialog by remember { mutableStateOf(false) }
    var showFontPicker by remember { mutableStateOf(false) }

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

        // ===================== APARIENCIA =====================
        item(key = "h_ap") { SettingsSectionHeader("Apariencia") }

        item(key = "preview") { AppearancePreview() }

        item(key = "font") {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.TextFields,
                    title = "Fuente",
                    subtitle = AppFonts.byId(settings.fontId).displayName,
                    onClick = { showFontPicker = true }
                )
            }
        }

        // Color de botones y acentos
        item(key = "accent_mode") {
            SettingsCard {
                SettingsDropdownRow(
                    icon = Icons.Rounded.ColorLens,
                    title = "Color de botones y acentos",
                    subtitle = "Automático (según la portada) o personalizado",
                    options = listOf(
                        "Automático" to AccentMode.AUTO,
                        "Personalizado" to AccentMode.FIXED
                    ),
                    selected = settings.accentMode,
                    onSelect = { settings.setAccentMode(it) }
                )
            }
        }
        if (settings.accentMode == AccentMode.FIXED) {
            item(key = "accent_palette") {
                ColorPaletteSection(
                    selected = settings.fixedAccentColor,
                    onSelect = { settings.setFixedAccentColor(it) }
                )
            }
        }

        // Cristal
        item(key = "glass_tint_mode") {
            SettingsCard {
                SettingsDropdownRow(
                    icon = Icons.Rounded.Brush,
                    title = "Tinte del cristal",
                    subtitle = "Color de fondo de los botones y tarjetas",
                    options = listOf(
                        "Blanco" to GlassTintMode.WHITE,
                        "Acento" to GlassTintMode.ACCENT,
                        "Personalizado" to GlassTintMode.CUSTOM
                    ),
                    selected = settings.glassTintMode,
                    onSelect = { settings.updateGlassTintMode(it) }
                )
            }
        }
        if (settings.glassTintMode == GlassTintMode.CUSTOM) {
            item(key = "glass_tint_color") {
                GlassTintColorSection(
                    selected = settings.glassTintColor,
                    onSelect = { settings.updateGlassTintColor(it) }
                )
            }
        }
        item(key = "glass_style") {
            SettingsCard {
                SettingsDropdownRow(
                    icon = Icons.Rounded.Brush,
                    title = "Estilo del cristal",
                    subtitle = "Base oscura translúcida o más transparente",
                    options = listOf(
                        "Ahumado" to GlassStyle.SMOKED,
                        "Claro" to GlassStyle.CLEAR
                    ),
                    selected = settings.glassStyle,
                    onSelect = { settings.updateGlassStyle(it) }
                )
            }
        }
        item(key = "glass_intensity") {
            SettingsCard {
                SettingsSliderRow(
                    icon = Icons.Rounded.Brush,
                    title = "Intensidad del cristal",
                    subtitle = "Opacidad y brillo del vidrio",
                    value = settings.glassIntensity,
                    range = 0.4f..2.0f,
                    onChange = { settings.setGlassIntensity(it) },
                    formatValue = { "%.1f".format(it) }
                )
            }
        }
        item(key = "glass_glow") {
            SettingsCard {
                SettingsSliderRow(
                    icon = Icons.Rounded.Brush,
                    title = "Brillo del borde",
                    subtitle = "Luz del borde del cristal",
                    value = settings.glassBorderGlow,
                    range = 0f..1f,
                    onChange = { settings.updateGlassBorderGlow(it) },
                    formatValue = { "%.2f".format(it) }
                )
            }
        }

        // Tema
        item(key = "theme") {
            SettingsCard {
                SettingsDropdownRow(
                    icon = Icons.Rounded.DarkMode,
                    title = "Tema",
                    subtitle = "Cambia el fondo base",
                    options = listOf(
                        "Oscuro" to ThemeMode.DARK,
                        "Negro AMOLED" to ThemeMode.AMOLED
                    ),
                    selected = settings.theme,
                    onSelect = { settings.setTheme(it) }
                )
            }
        }

        // Reduce + rendimiento
        item(key = "reduce") {
            SettingsCard {
                SettingsSwitchRow(
                    icon = Icons.Rounded.Speed,
                    title = "Reducir animaciones",
                    subtitle = "Transiciones instantáneas",
                    checked = settings.reduceAnimations,
                    onChange = { settings.setReduceAnimations(it) }
                )
            }
        }
        item(key = "performance") {
            SettingsCard {
                SettingsSwitchRow(
                    icon = Icons.Rounded.Speed,
                    title = "Modo rendimiento",
                    subtitle = "Apaga desenfoques y efectos pesados para que la app vaya más fluida en celulares modestos",
                    checked = settings.performanceMode,
                    onChange = { settings.updatePerformanceMode(it) }
                )
            }
        }

        item(key = "reset_ap") {
            SectionResetButton(onReset = { settings.resetAppearance() })
        }

        // ===================== REPRODUCCIÓN =====================
        item(key = "h_rep") { SettingsSectionHeader("Reproducción") }

        item(key = "fade") {
            SettingsCard {
                SettingsSliderRow(
                    icon = Icons.Rounded.Tune,
                    title = "Fundido al cambiar de canción",
                    subtitle = "Baja y sube el volumen al final e inicio",
                    value = settings.fadeSeconds.toFloat(),
                    range = 0f..10f,
                    onChange = { settings.setFadeSeconds(it.roundToInt()) },
                    formatValue = { "${it.roundToInt()} s" }
                )
            }
        }
        item(key = "restore") {
            SettingsCard {
                SettingsSwitchRow(
                    icon = Icons.Rounded.History,
                    title = "Reanudar al abrir la app",
                    subtitle = "Deja la última canción en pausa al arrancar",
                    checked = settings.restoreSession,
                    onChange = { settings.setRestoreSession(it) }
                )
            }
        }
        item(key = "skip") {
            SettingsCard {
                SettingsSwitchRow(
                    icon = Icons.Rounded.FastForward,
                    title = "Saltar silencios",
                    subtitle = "Salta los tramos sin sonido",
                    checked = settings.skipSilence,
                    onChange = {
                        settings.setSkipSilence(it)
                        vm.applyPlaybackSettings()
                    }
                )
            }
        }
        item(key = "speed") {
            SettingsCard {
                SettingsDropdownRow(
                    icon = Icons.Rounded.Speed,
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
        }
        item(key = "unplug") {
            SettingsCard {
                SettingsSwitchRow(
                    icon = Icons.Rounded.Headphones,
                    title = "Pausar al desconectar auriculares",
                    subtitle = "Pausa cuando se desconecta la salida",
                    checked = settings.pauseOnUnplug,
                    onChange = {
                        settings.setPauseOnUnplug(it)
                        vm.applyPlaybackSettings()
                    }
                )
            }
        }
        item(key = "reset_rep") {
            SectionResetButton(onReset = {
                settings.resetPlayback()
                vm.applyPlaybackSettings()
            })
        }

        // ===================== ECUALIZADOR =====================
        item(key = "h_eq") { SettingsSectionHeader("Ecualizador") }
        item(key = "eq_open") {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.Equalizer,
                    title = "Ecualizador",
                    subtitle = "Bandas, preajustes y refuerzo de graves",
                    onClick = onOpenEqualizer
                )
            }
        }

        // ===================== TEMPORIZADOR =====================
        item(key = "h_timer") { SettingsSectionHeader("Temporizador de sueño") }
        item(key = "timer") { SleepTimerSection(vm) }

        // ===================== BIBLIOTECA =====================
        item(key = "h_bib") { SettingsSectionHeader("Biblioteca") }
        item(key = "folders") {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.Folder,
                    title = "Carpetas",
                    subtitle = "Elige qué carpetas mostrar",
                    onClick = onOpenFolders
                )
            }
        }
        item(key = "min_dur") {
            SettingsCard {
                SettingsDropdownRow(
                    icon = Icons.Rounded.MusicNote,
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
        }
        item(key = "def_sort") {
            SettingsCard {
                SettingsDropdownRow(
                    icon = Icons.Rounded.Sort,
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
        }
        item(key = "rescan") {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.Refresh,
                    title = "Volver a escanear",
                    subtitle = "Actualiza la biblioteca",
                    onClick = { vm.rescanLibrary() }
                )
            }
        }
        item(key = "clear_art") {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.Delete,
                    title = "Limpiar caché de portadas",
                    subtitle = "Libera memoria de imágenes",
                    onClick = {
                        ArtworkLoader.clear()
                        Toast.makeText(context, "Caché de portadas limpiada", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
        item(key = "reset_bib") {
            SectionResetButton(onReset = {
                settings.resetLibrary()
                vm.rescanLibrary()
            })
        }

        // ===================== ACERCA DE =====================
        item(key = "h_about") { SettingsSectionHeader("Acerca de") }
        item(key = "about") {
            SettingsCard {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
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
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .clickable {
                                try {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://github.com/tu-macho-castigador/Musica")
                                        )
                                    )
                                } catch (_: Exception) {
                                }
                            }
                            .padding(vertical = 8.dp)
                    )
                }
            }
        }
        item(key = "reset") {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.Settings,
                    title = "Restablecer ajustes",
                    subtitle = "Vuelve todo a los valores por defecto",
                    onClick = { showResetDialog = true }
                )
            }
        }
        item(key = "spacer") { Spacer(Modifier.height(24.dp)) }
    }

    if (showFontPicker) {
        FontPickerDialog(
            currentFontId = settings.fontId,
            onSelect = { settings.updateFontId(it) },
            onDismiss = { showFontPicker = false }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Restablecer ajustes") },
            text = { Text("¿Seguro? Todos los ajustes volverán a sus valores iniciales: apariencia, reproducción, ecualizador y biblioteca.") },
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

// ---- Vista previa en vivo de Apariencia ----

@Composable
private fun AppearancePreview() {
    val accent = LocalAccent.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .glass(RoundedCornerShape(20.dp), strength = 0.9f)
            .padding(16.dp)
    ) {
        Text(
            text = "Aa  Tu música, tu estilo",
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .glass(RoundedCornerShape(14.dp), strength = 0.8f)
                    .padding(12.dp)
            ) {
                Text(
                    text = "Tarjeta de cristal",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Botón",
                    color = accent.onColor(),
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

// ---- Paleta de color de acento (16 colores + "Otro color…") ----

@Composable
private fun ColorPaletteSection(
    selected: Int,
    onSelect: (Int) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }
    val colors = listOf(
        0xFF8E7CF3.toInt(), // violeta (default)
        0xFF5B8DEF.toInt(), // azul
        0xFF4CAF7A.toInt(), // verde
        0xFFFF8C42.toInt(), // naranja
        0xFFE85D75.toInt(), // rosa
        0xFFFFC94D.toInt(), // amarillo
        0xFF4DDBDB.toInt(), // turquesa
        0xFFB388FF.toInt(), // lavanda
        0xFFFF6E6E.toInt(), // rojo suave
        0xFFFF5C8A.toInt(), // magenta
        0xFF00BFA5.toInt(), // esmeralda
        0xFF2979FF.toInt(), // azul intenso
        0xFF651FFF.toInt(), // violeta profundo
        0xFFD500F9.toInt(), // magenta intenso
        0xFF64DD17.toInt(), // lima
        0xFFFFAB00.toInt()  // ámbar
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .glass(RoundedCornerShape(16.dp), strength = 0.7f)
            .padding(12.dp)
    ) {
        colors.chunked(8).forEach { rowColors ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                rowColors.forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(color))
                            .border(
                                width = if (color == selected) 3.dp else 1.dp,
                                color = if (color == selected) Color.White
                                else Color.White.copy(alpha = 0.3f),
                                shape = CircleShape
                            )
                            .clickable { onSelect(color) }
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { showPicker = true }
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Otro color…",
                color = LocalAccent.current,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
    if (showPicker) {
        ColorPickerDialog(
            initialColor = selected,
            onConfirm = { color ->
                onSelect(color)
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}

// ---- Paleta de color para tinte del cristal ----

@Composable
private fun GlassTintColorSection(
    selected: Int,
    onSelect: (Int) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }
    val colors = listOf(
        0xFFB3E5FC.toInt(), // azul claro (default)
        0xFFFFFFFF.toInt(), // blanco
        0xFFFFF9C4.toInt(), // amarillo pálido
        0xFFC8E6C9.toInt(), // verde pálido
        0xFFFFCCBC.toInt(), // naranja pálido
        0xFFE1BEE7.toInt(), // lavanda pálido
        0xFFF8BBD0.toInt(), // rosa pálido
        0xFFB2EBF2.toInt()  // cian pálido
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .glass(RoundedCornerShape(16.dp), strength = 0.7f)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            colors.forEach { color ->
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(color))
                        .border(
                            width = if (color == selected) 3.dp else 1.dp,
                            color = if (color == selected) Color.White
                            else Color.White.copy(alpha = 0.3f),
                            shape = CircleShape
                        )
                        .clickable { onSelect(color) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { showPicker = true }
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Otro color…",
                color = LocalAccent.current,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
    if (showPicker) {
        ColorPickerDialog(
            initialColor = selected,
            onConfirm = { color ->
                onSelect(color)
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}

// ---- Sección del temporizador de sueño ----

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
            .glass(RoundedCornerShape(16.dp), strength = 0.7f)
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