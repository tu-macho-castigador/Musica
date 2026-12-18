package com.prisma.music.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer

/**
 * Gestiona Equalizer y BassBoost sobre el audioSessionId del ExoPlayer.
 * Todas las operaciones capturan excepciones: en dispositivos sin soporte
 * el manager queda como "no soportado" y no crashea.
 */
class EqualizerManager {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var attachedSessionId: Int = 0

    var attached: Boolean = false
        private set
    var supported: Boolean = false
        private set
    var numberOfBands: Int = 0
        private set
    /** [min, max] en milibeles (-1500..1500 típicamente). */
    var bandLevelRange: IntArray = intArrayOf(0, 0)
        private set
    /** Frecuencia central de cada banda en Hz. */
    var bandFrequenciesHz: List<Int> = emptyList()
        private set
    var presetNames: List<String> = emptyList()
        private set

    fun attach(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        if (audioSessionId == attachedSessionId && attached) return
        releaseInternal()

        attachedSessionId = audioSessionId
        try {
            val eq = Equalizer(0, audioSessionId)
            val bb = BassBoost(0, audioSessionId)
            equalizer = eq
            bassBoost = bb
            attached = true

            val bands = eq.numberOfBands.toInt()
            numberOfBands = bands
            val range = eq.bandLevelRange
            bandLevelRange = intArrayOf(range[0].toInt(), range[1].toInt())

            val freqs = ArrayList<Int>(bands)
            for (i in 0 until bands) {
                // getCenterFreq devuelve milihercios
                freqs.add(eq.getCenterFreq(i.toShort()) / 1000)
            }
            bandFrequenciesHz = freqs

            val presets = ArrayList<String>()
            val presetCount = eq.numberOfPresets.toInt()
            for (p in 0 until presetCount) {
                presets.add(eq.getPresetName(p.toShort()))
            }
            presetNames = presets

            supported = bands > 0
        } catch (e: Exception) {
            attached = false
            supported = false
            releaseInternal()
        }
    }

    fun setEnabled(enabled: Boolean) {
        try {
            equalizer?.enabled = enabled
        } catch (_: Exception) {
        }
        try {
            bassBoost?.enabled = enabled
        } catch (_: Exception) {
        }
    }

    fun setBandLevel(band: Int, levelMillibels: Short) {
        try {
            equalizer?.setBandLevel(band.toShort(), levelMillibels)
        } catch (_: Exception) {
        }
    }

    fun setPreset(preset: Int) {
        try {
            equalizer?.usePreset(preset.toShort())
        } catch (_: Exception) {
        }
    }

    fun setBassBoost(strength: Int) {
        try {
            bassBoost?.setStrength(strength.coerceIn(0, 1000).toShort())
        } catch (_: Exception) {
        }
    }

    fun release() {
        releaseInternal()
        attachedSessionId = 0
        attached = false
        supported = false
        numberOfBands = 0
        bandLevelRange = intArrayOf(0, 0)
        bandFrequenciesHz = emptyList()
        presetNames = emptyList()
    }

    private fun releaseInternal() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        try {
            bassBoost?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        bassBoost = null
    }
}