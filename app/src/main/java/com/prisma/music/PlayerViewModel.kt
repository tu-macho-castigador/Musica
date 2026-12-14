package com.prisma.music

import android.app.Application
import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.prisma.music.data.Library
import com.prisma.music.data.MusicFolder
import com.prisma.music.data.MusicRepository
import com.prisma.music.data.Song
import com.prisma.music.playback.PlaybackService
import com.prisma.music.ui.extractColors
import com.prisma.music.ui.theme.DefaultAccent
import com.prisma.music.ui.theme.DefaultAccentDark
import kotlinx.coroutines.launch
import kotlin.random.Random

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MusicRepository(application)
    private val prefs = application.getSharedPreferences("prisma_prefs", Context.MODE_PRIVATE)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var allSongs: List<Song> = emptyList()
    private var songsById: Map<Long, Song> = emptyMap()
    private var colorSongId: Long? = null

    // ---- Biblioteca ----
    var library by mutableStateOf(Library())
        private set
    var folders by mutableStateOf<List<MusicFolder>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set

    // ---- Colores de la canción actual ----
    var accent by mutableStateOf(DefaultAccent)
        private set
    var accentDark by mutableStateOf(DefaultAccentDark)
        private set

    // ---- Estado del reproductor ----
    var current by mutableStateOf<Song?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var shuffle by mutableStateOf(false)
        private set
    var repeatMode by mutableIntStateOf(Player.REPEAT_MODE_OFF)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set
    var queue by mutableStateOf<List<Song>>(emptyList())
        private set
    var queueIndex by mutableIntStateOf(0)
        private set

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFrom(player)
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val app = getApplication<Application>()
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                val c = future.get()
                controller = c
                c.addListener(listener)
                syncFrom(c)
            } catch (e: Exception) {
                controllerFuture = null
            }
        }, ContextCompat.getMainExecutor(app))
    }

    fun loadLibrary() {
        viewModelScope.launch {
            loading = true
            allSongs = repository.loadAllSongs()
            songsById = allSongs.associateBy { it.id }
            applyFolderFilter()
            loading = false
            controller?.let { syncFrom(it) }
        }
    }

    // ---- Carpetas ----

    /**
     * Decide qué carpetas se ven. La primera vez que aparece una carpeta se desactiva
     * sola si parece de WhatsApp o de grabaciones/notas de voz; después manda lo que
     * el usuario elija con los interruptores.
     */
    private suspend fun applyFolderFilter() {
        val known = (prefs.getStringSet(KEY_KNOWN, null) ?: emptySet()).toMutableSet()
        val disabled = (prefs.getStringSet(KEY_DISABLED, null) ?: emptySet()).toMutableSet()
        val counts = allSongs.groupingBy { it.folder }.eachCount()

        var changed = false
        for (path in counts.keys) {
            if (known.add(path)) {
                changed = true
                if (looksLikeJunkFolder(path)) disabled.add(path)
            }
        }
        if (changed) {
            prefs.edit()
                .putStringSet(KEY_KNOWN, known)
                .putStringSet(KEY_DISABLED, disabled)
                .apply()
        }

        folders = counts.map { (path, count) ->
            MusicFolder(path, folderName(path), count, path !in disabled)
        }.sortedBy { it.name.lowercase() }

        val visible = allSongs.filter { it.folder !in disabled }
        library = repository.buildLibrary(visible)
    }

    fun setFolderEnabled(path: String, enabled: Boolean) {
        val disabled = (prefs.getStringSet(KEY_DISABLED, null) ?: emptySet()).toMutableSet()
        if (enabled) disabled.remove(path) else disabled.add(path)
        prefs.edit().putStringSet(KEY_DISABLED, disabled).apply()
        viewModelScope.launch { applyFolderFilter() }
    }

    fun setAllFolders(enabled: Boolean) {
        val disabled: MutableSet<String> =
            if (enabled) mutableSetOf() else folders.map { it.path }.toMutableSet()
        prefs.edit().putStringSet(KEY_DISABLED, disabled).apply()
        viewModelScope.launch { applyFolderFilter() }
    }

    // ---- Sincronización con el reproductor ----

    private fun syncFrom(player: Player) {
        val newCurrent = player.currentMediaItem?.mediaId?.toLongOrNull()?.let { songsById[it] }
        current = newCurrent
        if (newCurrent?.id != colorSongId) {
            colorSongId = newCurrent?.id
            if (newCurrent != null) updateColors(newCurrent)
        }
        isPlaying = player.isPlaying
        shuffle = player.shuffleModeEnabled
        repeatMode = player.repeatMode
        positionMs = player.currentPosition.coerceAtLeast(0L)
        durationMs = player.duration.coerceAtLeast(0L)
        queueIndex = player.currentMediaItemIndex
        queue = (0 until player.mediaItemCount).mapNotNull { index ->
            songsById[player.getMediaItemAt(index).mediaId.toLongOrNull()]
        }
    }

    private fun updateColors(song: Song) {
        viewModelScope.launch {
            val colors: Pair<Color, Color>? = extractColors(getApplication<Application>(), song)
            if (colors != null && colorSongId == song.id) {
                accent = colors.first
                accentDark = colors.second
            }
        }
    }

    fun updatePosition() {
        controller?.let { positionMs = it.currentPosition.coerceAtLeast(0L) }
    }

    // ---- Acciones ----

    /**
     * Reproduce una lista empezando por [startIndex]. Si la lista es enorme,
     * solo se envía un tramo alrededor de la canción elegida para no saturar al servicio.
     */
    fun play(songs: List<Song>, startIndex: Int, shuffleOn: Boolean = false) {
        val c = controller ?: return
        if (songs.isEmpty()) return
        val safeStart = startIndex.coerceIn(0, songs.size - 1)

        val from: Int
        val to: Int
        if (songs.size <= MAX_QUEUE) {
            from = 0
            to = songs.size
        } else {
            from = (safeStart - MAX_QUEUE / 3).coerceAtLeast(0)
            to = (from + MAX_QUEUE).coerceAtMost(songs.size)
        }
        val window = songs.subList(from, to)

        c.shuffleModeEnabled = shuffleOn
        c.setMediaItems(window.map { it.toMediaItem() }, safeStart - from, 0L)
        c.prepare()
        c.play()
    }

    fun playShuffled(songs: List<Song>) {
        if (songs.isEmpty()) return
        play(songs, Random.nextInt(songs.size), shuffleOn = true)
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) {
            c.pause()
        } else {
            if (c.playbackState == Player.STATE_IDLE) c.prepare()
            if (c.playbackState == Player.STATE_ENDED) c.seekToDefaultPosition()
            c.play()
        }
    }

    fun next() {
        controller?.seekToNext()
    }

    fun previous() {
        controller?.seekToPrevious()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
        this.positionMs = positionMs
    }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
    }

    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun playQueueIndex(index: Int) {
        val c = controller ?: return
        c.seekToDefaultPosition(index)
        c.play()
    }

    fun playNext(song: Song) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) {
            play(listOf(song), 0)
        } else {
            c.addMediaItem(c.currentMediaItemIndex + 1, song.toMediaItem())
        }
    }

    fun addToQueue(song: Song) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) {
            play(listOf(song), 0)
        } else {
            c.addMediaItem(song.toMediaItem())
        }
    }

    override fun onCleared() {
        controller?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }

    private companion object {
        const val MAX_QUEUE = 300
        const val KEY_KNOWN = "known_folders"
        const val KEY_DISABLED = "disabled_folders"

        val JUNK_WORDS = listOf(
            "whatsapp", "recording", "grabaci", "voice", "nota de voz", "notas de voz",
            "llamada", "sound recorder"
        )

        fun looksLikeJunkFolder(path: String): Boolean {
            val lower = path.lowercase()
            return JUNK_WORDS.any { lower.contains(it) }
        }

        fun folderName(path: String): String =
            if (path.isEmpty()) "Almacenamiento" else path.substringAfterLast('/')
    }
}
