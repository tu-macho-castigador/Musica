package com.prisma.music.playback

import androidx.media3.exoplayer.ExoPlayer

/**
 * Puente para acceder al ExoPlayer real desde la propia app (mismo proceso).
 * Se usa para funciones que MediaController no expone: ecualizador,
 * saltar silencios, pausar al final de la canción, volumen para fundidos.
 *
 * IMPORTANTE: cualquier acceso a este ExoPlayer debe hacerse en el hilo principal.
 */
object PlaybackBridge {
    @Volatile
    var player: ExoPlayer? = null
}