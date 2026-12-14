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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import com.prisma.music.data.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Carga las portadas desde el teléfono y las guarda en memoria para no repetir trabajo. */
object ArtworkLoader {
    private val cache = object : LruCache<String, Bitmap>(32 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    suspend fun load(context: Context, song: Song, px: Int): Bitmap? = withContext(Dispatchers.IO) {
        val key = "${if (song.albumId > 0) song.albumId else -song.id}:$px"
        val cached = cache.get(key)
        if (cached != null) {
            cached
        } else {
            try {
                val bitmap = context.contentResolver.loadThumbnail(song.uri, Size(px, px), null)
                cache.put(key, bitmap)
                bitmap
            } catch (e: Exception) {
                null
            }
        }
    }
}

/**
 * Saca de la portada un color vivo (para acentos) y uno oscuro (para fondos).
 * Devuelve null si la canción no tiene portada.
 */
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

/** Portada ampliada y muy difuminada, que cambia suavemente al cambiar de canción. */
@Composable
fun BlurredArtworkBackground(song: Song?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, song?.id) {
        value = if (song == null) null else ArtworkLoader.load(context, song, 300)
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
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.5f
                        scaleY = 1.5f
                    }
                    .blur(60.dp)
            )
        } else {
            Box(Modifier.fillMaxSize())
        }
    }
}
