package com.prisma.music.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Una playlist propia del usuario. */
data class Playlist(
    val id: String,
    val name: String,
    val songIds: List<Long>
)

/** Un evento de reproducción (id + instante). */
data class PlayEvent(
    val songId: Long,
    val timestamp: Long
)

/**
 * Favoritos, historial, conteo de reproducciones, playlists propias y
 * búsquedas recientes. Todo local. Persiste entre sesiones.
 *
 * Favoritos / historial / conteo / búsquedas viven en SharedPreferences.
 * Las playlists viven en un archivo JSON (playlists.json) por tamaño.
 */
class UserDataRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("prisma_userdata", Context.MODE_PRIVATE)
    private val playlistsFile = File(context.filesDir, "playlists.json")

    var favorites by mutableStateOf(loadFavorites())
        private set
    var history by mutableStateOf(loadHistory())
        private set
    var playCounts by mutableStateOf(loadPlayCounts())
        private set
    var playlists by mutableStateOf(loadPlaylists())
        private set
    var recentSearches by mutableStateOf(loadRecentSearches())
        private set

    // ---- Favoritos ----

    fun isFavorite(songId: Long): Boolean = songId in favorites

    fun toggleFavorite(songId: Long) {
        val updated = favorites.toMutableSet()
        if (!updated.remove(songId)) updated.add(songId)
        favorites = updated
        prefs.edit().putString(KEY_FAVORITES, updated.joinToString(",")).apply()
    }

    private fun loadFavorites(): Set<Long> {
        val str = prefs.getString(KEY_FAVORITES, "") ?: ""
        if (str.isEmpty()) return emptySet()
        return str.split(",").mapNotNull { it.toLongOrNull() }.toSet()
    }

    // ---- Historial y conteo ----

    /**
     * Registra una reproducción: añade el evento al historial (máx. 200) y suma
     * uno al contador de esa canción. Llamar solo cuando la canción llevó
     * algunos segundos sonando (para no contar "skips").
     */
    fun recordPlay(songId: Long) {
        val now = System.currentTimeMillis()
        history = (listOf(PlayEvent(songId, now)) + history).take(MAX_HISTORY)
        saveHistory()

        val updated = playCounts.toMutableMap()
        updated[songId] = (updated[songId] ?: 0) + 1
        playCounts = updated
        savePlayCounts()
    }

    /** Borra el historial y los contadores. Los favoritos y playlists se conservan. */
    fun clearHistory() {
        history = emptyList()
        playCounts = emptyMap()
        saveHistory()
        savePlayCounts()
    }

    private fun loadHistory(): List<PlayEvent> {
        return try {
            val text = prefs.getString(KEY_HISTORY, "[]") ?: "[]"
            val arr = JSONArray(text)
            val list = ArrayList<PlayEvent>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(PlayEvent(o.getLong("id"), o.getLong("t")))
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveHistory() {
        try {
            val arr = JSONArray()
            for (e in history) {
                arr.put(JSONObject().apply {
                    put("id", e.songId)
                    put("t", e.timestamp)
                })
            }
            prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
        } catch (_: Exception) {
        }
    }

    private fun loadPlayCounts(): Map<Long, Int> {
        return try {
            val text = prefs.getString(KEY_PLAY_COUNTS, "{}") ?: "{}"
            val obj = JSONObject(text)
            val map = HashMap<Long, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val id = key.toLongOrNull() ?: continue
                map[id] = obj.optInt(key, 0)
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun savePlayCounts() {
        try {
            val obj = JSONObject()
            for ((id, count) in playCounts) {
                obj.put(id.toString(), count)
            }
            prefs.edit().putString(KEY_PLAY_COUNTS, obj.toString()).apply()
        } catch (_: Exception) {
        }
    }

    // ---- Playlists ----

    fun createPlaylist(name: String): Playlist {
        val playlist = Playlist(
            id = System.currentTimeMillis().toString(),
            name = name.trim().ifEmpty { "Nueva playlist" },
            songIds = emptyList()
        )
        playlists = playlists + playlist
        savePlaylists()
        return playlist
    }

    fun renamePlaylist(id: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        playlists = playlists.map { if (it.id == id) it.copy(name = trimmed) else it }
        savePlaylists()
    }

    fun deletePlaylist(id: String) {
        playlists = playlists.filter { it.id != id }
        savePlaylists()
    }

    fun addToPlaylist(playlistId: String, songId: Long) {
        playlists = playlists.map {
            if (it.id == playlistId && songId !in it.songIds) {
                it.copy(songIds = it.songIds + songId)
            } else it
        }
        savePlaylists()
    }

    fun removeFromPlaylist(playlistId: String, songId: Long) {
        playlists = playlists.map {
            if (it.id == playlistId) it.copy(songIds = it.songIds - songId) else it
        }
        savePlaylists()
    }

    private fun loadPlaylists(): List<Playlist> {
        return try {
            if (!playlistsFile.exists()) return emptyList()
            val arr = JSONArray(playlistsFile.readText())
            val list = ArrayList<Playlist>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val idsArr = o.optJSONArray("ids") ?: JSONArray()
                val ids = ArrayList<Long>(idsArr.length())
                for (j in 0 until idsArr.length()) {
                    ids.add(idsArr.getLong(j))
                }
                list.add(
                    Playlist(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        songIds = ids
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun savePlaylists() {
        try {
            val arr = JSONArray()
            for (p in playlists) {
                arr.put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("ids", JSONArray(p.songIds))
                })
            }
            playlistsFile.writeText(arr.toString())
        } catch (_: Exception) {
        }
    }

    // ---- Búsquedas recientes ----

    fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        val updated = (listOf(trimmed) + recentSearches.filter { it != trimmed })
            .take(MAX_SEARCHES)
        recentSearches = updated
        saveRecentSearches()
    }

    fun clearRecentSearches() {
        recentSearches = emptyList()
        saveRecentSearches()
    }

    private fun loadRecentSearches(): List<String> {
        return try {
            val text = prefs.getString(KEY_SEARCHES, "[]") ?: "[]"
            val arr = JSONArray(text)
            val list = ArrayList<String>(arr.length())
            for (i in 0 until arr.length()) {
                list.add(arr.getString(i))
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveRecentSearches() {
        try {
            val arr = JSONArray()
            for (s in recentSearches) arr.put(s)
            prefs.edit().putString(KEY_SEARCHES, arr.toString()).apply()
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_HISTORY = "history"
        private const val KEY_PLAY_COUNTS = "play_counts"
        private const val KEY_SEARCHES = "recent_searches"
        private const val MAX_HISTORY = 200
        private const val MAX_SEARCHES = 10
    }
}