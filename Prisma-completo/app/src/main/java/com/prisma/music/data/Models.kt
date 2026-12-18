package com.prisma.music.data

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

@Immutable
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
    val folder: String = "",
    val dateAdded: Long = 0L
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

@Immutable
data class Album(
    val id: Long,
    val name: String,
    val artist: String,
    val songs: List<Song>
)

@Immutable
data class Artist(
    val name: String,
    val songs: List<Song>
)

@Immutable
data class Library(
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList()
)

@Immutable
data class MusicFolder(
    val path: String,
    val name: String,
    val count: Int,
    val enabled: Boolean
)