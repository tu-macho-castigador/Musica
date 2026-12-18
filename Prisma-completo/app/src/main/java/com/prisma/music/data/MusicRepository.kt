package com.prisma.music.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Lee la música guardada en el teléfono usando MediaStore. No usa internet. */
class MusicRepository(private val context: Context) {

    /**
     * @param minDurationMs filtra canciones más cortas que esto. Por defecto 30 s
     *   (igual que antes); el usuario puede cambiarlo en Ajustes > Biblioteca.
     */
    suspend fun loadAllSongs(minDurationMs: Long = 30_000): List<Song> =
        withContext(Dispatchers.IO) { querySongs(minDurationMs) }

    suspend fun buildLibrary(songs: List<Song>): Library = withContext(Dispatchers.Default) {
        val albums = songs
            .groupBy { it.albumId }
            .map { (albumId, list) ->
                val artists = list.map { it.artist }.distinct()
                Album(
                    id = albumId,
                    name = list.first().album,
                    artist = if (artists.size == 1) artists.first() else "Varios artistas",
                    songs = list.sortedWith(compareBy({ it.trackNumber }, { it.title.lowercase() }))
                )
            }
            .sortedBy { it.name.lowercase() }

        val artists = songs
            .groupBy { it.artist }
            .map { (name, list) -> Artist(name, list) }
            .sortedBy { it.name.lowercase() }

        Library(songs, albums, artists)
    }

    private fun querySongs(minDurationMs: Long): List<Song> {
        val result = mutableListOf<Song>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val albumArtBase = Uri.parse("content://media/external/audio/albumart")

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.DATE_ADDED
        )
        val selection =
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND " +
                "${MediaStore.Audio.Media.DURATION} >= $minDurationMs"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        try {
            context.contentResolver.query(collection, projection, selection, null, sortOrder)
                ?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                    val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                    val pathCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
                    val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val albumId = cursor.getLong(albumIdCol)
                        val folder = (cursor.getString(pathCol) ?: "").trim().trimEnd('/')
                        result.add(
                            Song(
                                id = id,
                                title = cursor.getString(titleCol).cleanOr("Sin título"),
                                artist = cursor.getString(artistCol).cleanOr("Artista desconocido"),
                                album = cursor.getString(albumCol).cleanOr("Álbum desconocido"),
                                albumId = albumId,
                                durationMs = cursor.getLong(durationCol),
                                trackNumber = cursor.getInt(trackCol) % 1000,
                                uri = ContentUris.withAppendedId(collection, id),
                                artworkUri = ContentUris.withAppendedId(albumArtBase, albumId),
                                folder = folder,
                                dateAdded = cursor.getLong(dateAddedCol)
                            )
                        )
                    }
                }
        } catch (e: Exception) {
            // Si algo falla al leer, devolvemos lo que se alcanzó a leer.
        }
        return result
    }

    private fun String?.cleanOr(fallback: String): String {
        val text = this?.trim()
        return if (text.isNullOrEmpty() || text == "<unknown>") fallback else text
    }
}