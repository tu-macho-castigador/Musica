package com.prisma.music.ui

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import android.util.Size
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import com.prisma.music.data.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Cargador de portadas con caché en memoria (más grande que antes),
 * precarga de vecinas y deduplicación de cargas simultáneas.
 */
object ArtworkLoader {
    private val cache = object : LruCache<String, Bitmap>(64 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    private val inFlight = ConcurrentHashMap<String, Boolean>()

    private fun keyFor(song: Song, px: Int): String =
        "${if (song.albumId > 0) song.albumId else -song.id}:$px"

    suspend fun load(context: Context, song: Song, px: Int): Bitmap? =
        withContext(Dispatchers.IO) {
            val key = keyFor(song, px)
            cache.get(key)?.let { return@withContext it }
            if (inFlight.putIfAbsent(key, true) != null) {
                // Otra carga igual está en curso: esperamos (máx. ~2 s) y usamos su resultado.
                var waited = 0
                while (inFlight.containsKey(key) && waited < 2000) {
                    delay(20)
                    waited += 20
                }
                return@withContext cache.get(key)
            }
            try {
                val bmp = context.contentResolver.loadThumbnail(song.uri, Size(px, px), null)
                cache.put(key, bmp)
                bmp
            } catch (e: Exception) {
                null
            } finally {
                inFlight.remove(key)
            }
        }

    fun preload(context: Context, songs: List<Song>, px: Int) {
        for (song in songs) {
            val key = keyFor(song, px)
            if (cache.get(key) != null) continue
            if (inFlight.putIfAbsent(key, true) != null) continue
            Thread {
                try {
                    val bmp = context.contentResolver.loadThumbnail(song.uri, Size(px, px), null)
                    cache.put(key, bmp)
                } catch (_: Exception) {
                } finally {
                    inFlight.remove(key)
                }
            }.start()
        }
    }

    fun clear() {
        cache.evictAll()
    }
}

/** Saca de la portada un color vivo (acento) y uno oscuro (fondo). */
suspend fun extractColors(context: Context, song: Song): Pair<Color, Color>? =
    withContext(Dispatchers.Default) {
        val bitmap = ArtworkLoader.load(context, song, 200)
        if (bitmap == null) {
            null
        } else {
            val palette = Palette.from(bitmap).maximumColorCount(16).generate()
            val fallback = palette.getDominantColor(0xFF8E7CF3.toInt())

            var vibrant = Color(palette.getVibrantColor(palette.getLightVibrantColor(fallback)))
            if (vibrant.luminance() < 0.3f) vibrant = lerp(vibrant, Color.White, 0.4f)

            var dark = Color(palette.getDarkMutedColor(palette.getDarkVibrantColor(fallback)))
            if (dark.luminance() > 0.12f) dark = lerp(dark, Color.Black, 0.6f)

            Pair(vibrant, dark)
        }
    }

@Composable
fun Artwork(
    song: Song?,
    px: Int,
    modifier: Modifier = Modifier,
    corner: Dp = 12.dp
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, song?.id, px) {
        // Si pedimos una portada grande, primero mostramos la de 300
        // (si ya está en caché) para no parpadear.
        if (song != null && px >= 600) {
            val small = ArtworkLoader.load(context, song, 300)
            if (small != null) value = small
        }
        value = if (song == null) null else ArtworkLoader.load(context, song, px)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Fondo ampliado y "difuminado" usando una miniatura muy pequeña (96 px)
 * escalada a pantalla completa. El escalado ya se ve borroso y cuesta
 * poquísimo comparado con Modifier.blur sobre un bitmap grande.
 */
@Composable
fun BlurredArtworkBackground(song: Song?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, song?.id) {
        value = if (song == null) null else ArtworkLoader.load(context, song, 96)
    }

    Crossfade(
        targetState = bitmap,
        modifier = modifier,
        animationSpec = tween(800),
        label = "blurredBackground"
    ) { bmp ->
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(Modifier.fillMaxSize())
        }
    }
}