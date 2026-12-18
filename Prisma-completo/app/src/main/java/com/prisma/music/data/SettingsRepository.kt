package com.prisma.music.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class ThemeMode { DARK, AMOLED }

enum class AccentMode { AUTO, FIXED }

/**
 * Todos los ajustes de la app, observables por Compose (mutableStateOf) y
 * guardados en SharedPreferences al instante.
 */
class SettingsRepository(context: Context) {

    private val prefs = context.getSharedPreferences("prisma_settings", Context.MODE_PRIVATE)

    // ---- Onboarding ----
    @set:JvmName("assignHasSeenWelcome")
    var hasSeenWelcome by mutableStateOf(prefs.getBoolean(KEY_WELCOME, false))
        private set

    // ---- Apariencia ----
    @set:JvmName("assignTheme")
    var theme by mutableStateOf(loadTheme())
        private set
    @set:JvmName("assignAccentMode")
    var accentMode by mutableStateOf(loadAccentMode())
        private set
    @set:JvmName("assignFixedAccentColor")
    var fixedAccentColor by mutableStateOf(prefs.getInt(KEY_ACCENT_COLOR, DEFAULT_ACCENT_ARGB))
        private set
    @set:JvmName("assignGlassIntensity")
    var glassIntensity by mutableFloatStateOf(prefs.getFloat(KEY_GLASS, 1.0f))
        private set
    @set:JvmName("assignReduceAnimations")
    var reduceAnimations by mutableStateOf(prefs.getBoolean(KEY_REDUCE_ANIM, false))
        private set

    // ---- Reproducción ----
    @set:JvmName("assignFadeSeconds")
    var fadeSeconds by mutableIntStateOf(prefs.getInt(KEY_FADE, 0))
        private set
    @set:JvmName("assignRestoreSession")
    var restoreSession by mutableStateOf(prefs.getBoolean(KEY_RESTORE, true))
        private set
    @set:JvmName("assignSkipSilence")
    var skipSilence by mutableStateOf(prefs.getBoolean(KEY_SKIP_SILENCE, false))
        private set
    @set:JvmName("assignPlaybackSpeed")
    var playbackSpeed by mutableFloatStateOf(prefs.getFloat(KEY_SPEED, 1.0f))
        private set
    @set:JvmName("assignPauseOnUnplug")
    var pauseOnUnplug by mutableStateOf(prefs.getBoolean(KEY_PAUSE_UNPLUG, true))
        private set

    // ---- Ecualizador ----
    @set:JvmName("assignEqualizerEnabled")
    var equalizerEnabled by mutableStateOf(prefs.getBoolean(KEY_EQ_ENABLED, false))
        private set
    @set:JvmName("assignEqualizerPreset")
    var equalizerPreset by mutableIntStateOf(prefs.getInt(KEY_EQ_PRESET, -1))
        private set
    @set:JvmName("assignEqualizerBands")
    var equalizerBands by mutableStateOf(loadBands())
        private set
    @set:JvmName("assignBassBoost")
    var bassBoost by mutableIntStateOf(prefs.getInt(KEY_BASS_BOOST, 0))
        private set

    // ---- Biblioteca ----
    @set:JvmName("assignMinDurationSeconds")
    var minDurationSeconds by mutableIntStateOf(prefs.getInt(KEY_MIN_DURATION, 30))
        private set
    @set:JvmName("assignDefaultSort")
    var defaultSort by mutableStateOf(prefs.getString(KEY_DEFAULT_SORT, "title") ?: "title")
        private set

    // ---- Setters ----

    fun setHasSeenWelcome(value: Boolean) {
        hasSeenWelcome = value
        prefs.edit().putBoolean(KEY_WELCOME, value).apply()
    }

    fun setTheme(value: ThemeMode) {
        theme = value
        prefs.edit().putString(KEY_THEME, value.name).apply()
    }

    fun setAccentMode(value: AccentMode) {
        accentMode = value
        prefs.edit().putString(KEY_ACCENT_MODE, value.name).apply()
    }

    fun setFixedAccentColor(argb: Int) {
        fixedAccentColor = argb
        prefs.edit().putInt(KEY_ACCENT_COLOR, argb).apply()
    }

    fun setGlassIntensity(value: Float) {
        glassIntensity = value.coerceIn(0.4f, 2.0f)
        prefs.edit().putFloat(KEY_GLASS, glassIntensity).apply()
    }

    fun setReduceAnimations(value: Boolean) {
        reduceAnimations = value
        prefs.edit().putBoolean(KEY_REDUCE_ANIM, value).apply()
    }

    fun setFadeSeconds(value: Int) {
        fadeSeconds = value.coerceIn(0, 10)
        prefs.edit().putInt(KEY_FADE, fadeSeconds).apply()
    }

    fun setRestoreSession(value: Boolean) {
        restoreSession = value
        prefs.edit().putBoolean(KEY_RESTORE, value).apply()
    }

    fun setSkipSilence(value: Boolean) {
        skipSilence = value
        prefs.edit().putBoolean(KEY_SKIP_SILENCE, value).apply()
    }

    fun setPlaybackSpeed(value: Float) {
        playbackSpeed = value.coerceIn(0.5f, 2.0f)
        prefs.edit().putFloat(KEY_SPEED, playbackSpeed).apply()
    }

    fun setPauseOnUnplug(value: Boolean) {
        pauseOnUnplug = value
        prefs.edit().putBoolean(KEY_PAUSE_UNPLUG, value).apply()
    }

    fun setEqualizerEnabled(value: Boolean) {
        equalizerEnabled = value
        prefs.edit().putBoolean(KEY_EQ_ENABLED, value).apply()
    }

    fun setEqualizerPreset(preset: Int) {
        equalizerPreset = preset
        prefs.edit().putInt(KEY_EQ_PRESET, preset).apply()
    }

    fun setEqualizerBands(bands: List<Short>) {
        equalizerBands = bands
        prefs.edit().putString(KEY_EQ_BANDS, bands.joinToString(",")).apply()
    }

    fun setBassBoost(value: Int) {
        bassBoost = value.coerceIn(0, 1000)
        prefs.edit().putInt(KEY_BASS_BOOST, bassBoost).apply()
    }

    fun setMinDurationSeconds(value: Int) {
        minDurationSeconds = value.coerceIn(0, 120)
        prefs.edit().putInt(KEY_MIN_DURATION, minDurationSeconds).apply()
    }

    fun setDefaultSort(value: String) {
        defaultSort = value
        prefs.edit().putString(KEY_DEFAULT_SORT, value).apply()
    }

    fun resetToDefaults() {
        prefs.edit().clear().apply()
        hasSeenWelcome = false
        theme = ThemeMode.DARK
        accentMode = AccentMode.AUTO
        fixedAccentColor = DEFAULT_ACCENT_ARGB
        glassIntensity = 1.0f
        reduceAnimations = false
        fadeSeconds = 0
        restoreSession = true
        skipSilence = false
        playbackSpeed = 1.0f
        pauseOnUnplug = true
        equalizerEnabled = false
        equalizerPreset = -1
        equalizerBands = emptyList()
        bassBoost = 0
        minDurationSeconds = 30
        defaultSort = "title"
    }

    private fun loadTheme(): ThemeMode = try {
        ThemeMode.valueOf(prefs.getString(KEY_THEME, "DARK") ?: "DARK")
    } catch (_: Exception) {
        ThemeMode.DARK
    }

    private fun loadAccentMode(): AccentMode = try {
        AccentMode.valueOf(prefs.getString(KEY_ACCENT_MODE, "AUTO") ?: "AUTO")
    } catch (_: Exception) {
        AccentMode.AUTO
    }

    private fun loadBands(): List<Short> {
        val str = prefs.getString(KEY_EQ_BANDS, "") ?: ""
        if (str.isEmpty()) return emptyList()
        return str.split(",").mapNotNull { it.toShortOrNull() }
    }

    companion object {
        const val DEFAULT_ACCENT_ARGB: Int = 0xFF8E7CF3.toInt()

        private const val KEY_WELCOME = "has_seen_welcome"
        private const val KEY_THEME = "theme"
        private const val KEY_ACCENT_MODE = "accent_mode"
        private const val KEY_ACCENT_COLOR = "accent_color"
        private const val KEY_GLASS = "glass_intensity"
        private const val KEY_REDUCE_ANIM = "reduce_animations"
        private const val KEY_FADE = "fade_seconds"
        private const val KEY_RESTORE = "restore_session"
        private const val KEY_SKIP_SILENCE = "skip_silence"
        private const val KEY_SPEED = "playback_speed"
        private const val KEY_PAUSE_UNPLUG = "pause_on_unplug"
        private const val KEY_EQ_ENABLED = "eq_enabled"
        private const val KEY_EQ_PRESET = "eq_preset"
        private const val KEY_EQ_BANDS = "eq_bands"
        private const val KEY_BASS_BOOST = "bass_boost"
        private const val KEY_MIN_DURATION = "min_duration_seconds"
        private const val KEY_DEFAULT_SORT = "default_sort"
    }
}