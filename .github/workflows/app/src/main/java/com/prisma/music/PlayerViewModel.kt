package com.prisma.music

import android.app.Application
import android.content.ComponentName
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.prisma.music.data.Library
import com.prisma.music.data.MusicRepository
import com.prisma.music.data.Song
import com.prisma.music.playback.PlaybackService
import kotlinx.coroutines.launch
import kotlin.random.Random

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MusicRepository(application)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var songsById: Map<Long, Song> = emptyMap()

    // ---- Biblioteca ----
    var library by mutableStateOf(Library())
        private set
    var loading by mutableStateOf(false)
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
            val lib = repository.loadLibrary()
            songsById = lib.songs.associateBy { it.id }
            library = lib
            loading = false
            controller?.let { syncFrom(it) }
        }
    }

    private fun syncFrom(player: Player) {
        current = player.currentMediaItem?.mediaId?.toLongOrNull()?.let { songsById[it] }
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
    }
}
