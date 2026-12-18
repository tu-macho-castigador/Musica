package com.prisma.music.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Caché de la biblioteca en JSON dentro de filesDir.
 * Al abrir la app se lee primero (rápido) y luego se reescanea MediaStore.
 * Las URIs no se guardan: se reconstruyen desde el id al leer.
 */
object LibraryCache {
    private const val FILE_NAME = "library_cache.json"
    private val ALBUM_ART_BASE: Uri = Uri.parse("content://media/external/audio/albumart")

    fun save(context: Context, songs: List<Song>) {
        try {
            val arr = JSONArray()
            for (s in songs) arr.put(songToJson(s))
            File(context.filesDir, FILE_NAME).writeText(arr.toString())
        } catch (_: Exception) {
            // No es crítico: si falla, se reescanea al abrir.
        }
    }

    fun load(context: Context): List<Song> {
        return try {
            val file = File(context.filesDir, FILE_NAME)
            if (!file.exists()) return emptyList()
            val arr = JSONArray(file.readText())
            val list = ArrayList<Song>(arr.length())
            for (i in 0 until arr.length()) {
                jsonToSong(arr.getJSONObject(i))?.let { list.add(it) }
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun songToJson(s: Song): JSONObject = JSONObject().apply {
        put("id", s.id)
        put("title", s.title)
        put("artist", s.artist)
        put("album", s.album)
        put("albumId", s.albumId)
        put("durationMs", s.durationMs)
        put("trackNumber", s.trackNumber)
        put("folder", s.folder)
        put("dateAdded", s.dateAdded)
    }

    private fun jsonToSong(o: JSONObject): Song? {
        return try {
            val id = o.getLong("id")
            val albumId = o.optLong("albumId", 0L)
            val uri = ContentUris.withAppendedId(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id
            )
            val artworkUri = ContentUris.withAppendedId(ALBUM_ART_BASE, albumId)
            Song(
                id = id,
                title = o.optString("title", "Sin título"),
                artist = o.optString("artist", "Artista desconocido"),
                album = o.optString("album", "Álbum desconocido"),
                albumId = albumId,
                durationMs = o.optLong("durationMs", 0L),
                trackNumber = o.optInt("trackNumber", 0),
                uri = uri,
                artworkUri = artworkUri,
                folder = o.optString("folder", ""),
                dateAdded = o.optLong("dateAdded", 0L)
            )
        } catch (_: Exception) {
            null
        }
    }
}