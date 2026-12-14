package com.prisma.music.data

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val trackNumber: Int,
    val uri: Uri,
    val artworkUri: Uri,
    val folder: String = ""
) {
    fun toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(artworkUri)
                .build()
        )
        .build()
}

data class Album(
    val id: Long,
    val name: String,
    val artist: String,
    val songs: List<Song>
)

data class Artist(
    val name: String,
    val songs: List<Song>
)

data class Library(
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList()
)

/** Una carpeta del teléfono que contiene audio, con su interruptor de activada/desactivada. */
data class MusicFolder(
    val path: String,
    val name: String,
    val count: Int,
    val enabled: Boolean
)
