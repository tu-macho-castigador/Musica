package com.prisma.music

import android.Manifest
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.OptIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.prisma.music.data.Library
import com.prisma.music.data.LibraryCache
import com.prisma.music.data.MusicFolder
import com.prisma.music.data.MusicRepository
import com.prisma.music.data.SettingsRepository
import com.prisma.music.data.Song
import com.prisma.music.data.UserDataRepository
import com.prisma.music.playback.EqualizerManager
import com.prisma.music.playback.PlaybackBridge
import com.prisma.music.playback.PlaybackService
import com.prisma.music.ui.ArtworkLoader
import com.prisma.music.ui.extractColors
import com.prisma.music.ui.theme.DefaultAccent
import com.prisma.music.ui.theme.DefaultAccentDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MusicRepository(application)
    private val prefs = application.getSharedPreferences("prisma_prefs", Context.MODE_PRIVATE)

    val settingsRepo = SettingsRepository(application)
    val userDataRepo = UserDataRepository(application)
    val equalizer = EqualizerManager()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var allSongs: List<Song> = emptyList()
    var songsById: Map<Long, Song> = emptyMap()
        private set
    private var colorSongId: Long? = null

    private var queueIds: List<Long> = emptyList()
    private var queueIndexOf: Map<Long, Int> = emptyMap()
    private var lastSourceSignature: String = ""
    private var sessionRestoreAttempted: Boolean = false

    private var recordJob: Job? = null
    private var recordTargetSongId: Long? = null

    var sleepTimerRemainingMs by mutableStateOf<Long?>(null)
        private set
    var sleepTimerAtEndOfTrack by mutableStateOf(false)
        private set
    private var sleepTimerJob: Job? = null

    // ---- Biblioteca ----
    var library by mutableStateOf(Library())
        private set
    var folders by mutableStateOf<List<MusicFolder>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var cacheLoaded by mutableStateOf(false)
        private set

    // ---- Colores ----
    var accent by mutableStateOf(DefaultAccent)
        private set
    var accentDark by mutableStateOf(DefaultAccentDark)
        private set

    // ---- Reproductor ----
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
            val needSync = events.containsAny(
                Player.EVENT_TIMELINE_CHANGED,
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_IS_PLAYING_CHANGED,
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                Player.EVENT_REPEAT_MODE_CHANGED,
                Player.EVENT_POSITION_DISCONTINUITY
            )
            if (needSync) syncFrom(player, events)
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (sleepTimerAtEndOfTrack &&
                reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM
            ) {
                clearSleepTimer()
            }
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            equalizer.attach(audioSessionId)
            if (settingsRepo.equalizerEnabled) applyEqualizerSettings()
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
                applySkipSilence()
                c.setPlaybackParameters(PlaybackParameters(settingsRepo.playbackSpeed))
                syncFrom(c, null)
                maybeRestoreSession()
            } catch (e: Exception) {
                controllerFuture = null
            }
        }, ContextCompat.getMainExecutor(app))
    }

    fun loadLibrary() {
        viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) { LibraryCache.load(getApplication()) }
            if (cached.isNotEmpty() && allSongs.isEmpty()) {
                allSongs = cached
                songsById = cached.associateBy { it.id }
                applyFolderFilter()
            }
            cacheLoaded = true

            if (!hasAudioPermission()) {
                controller?.let { syncFrom(it, null) }
                maybeRestoreSession()
                return@launch
            }

            loading = true
            val scanned = repository.loadAllSongs(
                minDurationMs = settingsRepo.minDurationSeconds * 1000L
            )
            if (scanned.isNotEmpty() || cached.isEmpty()) {
                allSongs = scanned
                songsById = scanned.associateBy { it.id }
                applyFolderFilter()
                withContext(Dispatchers.IO) { LibraryCache.save(getApplication(), scanned) }
            }
            loading = false

            controller?.let { syncFrom(it, null) }
            maybeRestoreSession()
        }
    }

    fun rescanLibrary() {
        viewModelScope.launch {
            if (!hasAudioPermission()) return@launch
            loading = true
            val scanned = repository.loadAllSongs(
                minDurationMs = settingsRepo.minDurationSeconds * 1000L
            )
            allSongs = scanned
            songsById = scanned.associateBy { it.id }
            applyFolderFilter()
            withContext(Dispatchers.IO) { LibraryCache.save(getApplication(), scanned) }
            loading = false
            controller?.let { syncFrom(it, null) }
        }
    }

    /** Saltar silencios solo existe en ExoPlayer (no en MediaController): se aplica por el puente. */
    @OptIn(UnstableApi::class)
    private fun applySkipSilence() {
        PlaybackBridge.player?.skipSilenceEnabled = settingsRepo.skipSilence
    }

    fun applyPlaybackSettings() {
        val c = controller ?: return
        applySkipSilence()
        c.setPlaybackParameters(PlaybackParameters(settingsRepo.playbackSpeed))
    }

    // ---- Ecualizador ----

    fun ensureEqualizerAttached() {
        val sessionId = PlaybackBridge.player?.audioSessionId ?: 0
        if (sessionId > 0) {
            equalizer.attach(sessionId)
            if (settingsRepo.equalizerEnabled) applyEqualizerSettings()
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        settingsRepo.setEqualizerEnabled(enabled)
        if (enabled) {
            ensureEqualizerAttached()
            applyEqualizerSettings()
        } else {
            equalizer.setEnabled(false)
        }
    }

    fun setEqualizerBand(band: Int, level: Short) {
        val bands = settingsRepo.equalizerBands.toMutableList()
        while (bands.size <= band) bands.add(0)
        bands[band] = level
        settingsRepo.setEqualizerBands(bands)
        equalizer.setBandLevel(band, level)
    }

    fun setEqualizerPreset(preset: Int) {
        settingsRepo.setEqualizerPreset(preset)
        equalizer.setPreset(preset)
    }

    fun setBassBoost(value: Int) {
        settingsRepo.setBassBoost(value)
        equalizer.setBassBoost(value)
    }

    private fun applyEqualizerSettings() {
        if (!settingsRepo.equalizerEnabled) {
            equalizer.setEnabled(false)
            return
        }
        equalizer.setEnabled(true)
        settingsRepo.equalizerBands.forEachIndexed { index, level ->
            equalizer.setBandLevel(index, level)
        }
        if (settingsRepo.equalizerPreset >= 0) {
            equalizer.setPreset(settingsRepo.equalizerPreset)
        }
        equalizer.setBassBoost(settingsRepo.bassBoost)
    }

    fun resetAllSettings() {
        settingsRepo.resetToDefaults()
        applyPlaybackSettings()
        equalizer.setEnabled(false)
    }

    private fun hasAudioPermission(): Boolean {
        val app = getApplication<Application>()
        val perm = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(app, perm) == PackageManager.PERMISSION_GRANTED
    }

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

    private fun syncFrom(player: Player, events: Player.Events?) {
        val newCurrent = player.currentMediaItem?.mediaId?.toLongOrNull()?.let { songsById[it] }
        current = newCurrent
        if (newCurrent?.id != colorSongId) {
            colorSongId = newCurrent?.id
            if (newCurrent != null) updateColors(newCurrent)
        }
        isPlaying = player.isPlaying
        shuffle = player.shuffleModeEnabled
        repeatMode = player.repeatMode
        queueIndex = player.currentMediaItemIndex
        durationMs = player.duration.coerceAtLeast(0L)

        val timelineChanged = events == null ||
            events.contains(Player.EVENT_TIMELINE_CHANGED) ||
            events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION) ||
            queue.isEmpty()
        if (timelineChanged) rebuildQueue(player)

        if (events == null || events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
            preloadNeighbors(player)
        }

        maybeScheduleRecordPlay()
    }

    private fun rebuildQueue(player: Player) {
        val count = player.mediaItemCount
        val ids = ArrayList<Long>(count)
        var i = 0
        while (i < count) {
            player.getMediaItemAt(i).mediaId.toLongOrNull()?.let { ids.add(it) }
            i++
        }
        queueIds = ids
        val map = HashMap<Long, Int>(ids.size)
        var j = 0
        while (j < ids.size) {
            map[ids[j]] = j
            j++
        }
        queueIndexOf = map
        queue = ids.mapNotNull { songsById[it] }
    }

    private fun preloadNeighbors(player: Player) {
        val idx = player.currentMediaItemIndex
        val count = player.mediaItemCount
        if (idx < 0 || count == 0) return
        val targets = ArrayList<Song>(4)
        for (offset in intArrayOf(-1, 1, 2)) {
            val i = idx + offset
            if (i in 0 until count) {
                player.getMediaItemAt(i).mediaId.toLongOrNull()?.let { id ->
                    songsById[id]?.let { targets.add(it) }
                }
            }
        }
        if (targets.isNotEmpty()) {
            ArtworkLoader.preload(getApplication(), targets, 900)
        }
    }

    private fun maybeScheduleRecordPlay() {
        val song = current
        if (song == null || !isPlaying) {
            recordJob?.cancel()
            recordTargetSongId = null
            return
        }
        if (recordTargetSongId == song.id) return
        recordJob?.cancel()
        recordTargetSongId = song.id
        recordJob = viewModelScope.launch {
            delay(5_000)
            if (isPlaying && current?.id == song.id) {
                userDataRepo.recordPlay(song.id)
            }
        }
    }

    // ---- Sesión ----

    fun saveSession() {
        if (queueIds.isEmpty()) return
        prefs.edit()
            .putString(KEY_SESSION_IDS, queueIds.joinToString(","))
            .putInt(KEY_SESSION_INDEX, queueIndex)
            .putLong(KEY_SESSION_POSITION, positionMs)
            .putBoolean(KEY_SESSION_SHUFFLE, shuffle)
            .putInt(KEY_SESSION_REPEAT, repeatMode)
            .apply()
    }

    private fun maybeRestoreSession() {
        if (sessionRestoreAttempted) return
        val c = controller ?: return
        if (c.mediaItemCount > 0) {
            sessionRestoreAttempted = true
            return
        }
        if (songsById.isEmpty()) return
        if (!settingsRepo.restoreSession) {
            sessionRestoreAttempted = true
            return
        }
        sessionRestoreAttempted = true
        tryRestoreSession()
    }

    private fun tryRestoreSession() {
        val c = controller ?: return
        val idsStr = prefs.getString(KEY_SESSION_IDS, null) ?: return
        val ids = idsStr.split(",").mapNotNull { it.toLongOrNull() }
        if (ids.isEmpty()) return
        val songs = ids.mapNotNull { songsById[it] }
        if (songs.isEmpty()) return

        val index = prefs.getInt(KEY_SESSION_INDEX, 0).coerceIn(0, songs.size - 1)
        val position = prefs.getLong(KEY_SESSION_POSITION, 0L)
        val wasShuffle = prefs.getBoolean(KEY_SESSION_SHUFFLE, false)
        val wasRepeat = prefs.getInt(KEY_SESSION_REPEAT, Player.REPEAT_MODE_OFF)

        c.shuffleModeEnabled = wasShuffle
        c.repeatMode = wasRepeat
        c.setMediaItems(songs.map { it.toMediaItem() }, index, position)
        c.prepare()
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

    fun play(songs: List<Song>, startIndex: Int, shuffleOn: Boolean = false) {
        val c = controller ?: return
        if (songs.isEmpty()) return
        val safeStart = startIndex.coerceIn(0, songs.size - 1)
        val chosen = songs[safeStart]

        current = chosen
        isPlaying = true
        if (chosen.id != colorSongId) {
            colorSongId = chosen.id
            updateColors(chosen)
        }

        val signature = buildSignature(songs, shuffleOn)
        val sameSource = signature == lastSourceSignature && c.mediaItemCount > 0
        val fastIndex = if (sameSource) queueIndexOf[chosen.id] else null

        if (fastIndex != null && fastIndex in 0 until c.mediaItemCount) {
            c.seekToDefaultPosition(fastIndex)
            c.play()
            return
        }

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

        lastSourceSignature = signature
        c.shuffleModeEnabled = shuffleOn
        c.setMediaItems(window.map { it.toMediaItem() }, safeStart - from, 0L)
        c.prepare()
        c.play()
    }

    private fun buildSignature(songs: List<Song>, shuffleOn: Boolean): String {
        val n = songs.size
        if (n == 0) return "empty"
        val q1 = songs[n / 4].id
        val mid = songs[n / 2].id
        val q3 = songs[(n * 3) / 4].id
        return "$n:${songs.first().id}:$q1:$mid:$q3:${songs.last().id}:$shuffleOn"
    }

    fun playShuffled(songs: List<Song>) {
        if (songs.isEmpty()) return
        play(songs, Random.nextInt(songs.size), shuffleOn = true)
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) {
            c.pause()
            saveSession()
        } else {
            if (c.playbackState == Player.STATE_IDLE) c.prepare()
            if (c.playbackState == Player.STATE_ENDED) c.seekToDefaultPosition()
            c.play()
        }
    }

    fun next() { controller?.seekToNext() }
    fun previous() { controller?.seekToPrevious() }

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
        if (c.mediaItemCount == 0) play(listOf(song), 0)
        else c.addMediaItem(c.currentMediaItemIndex + 1, song.toMediaItem())
    }

    fun addToQueue(song: Song) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) play(listOf(song), 0)
        else c.addMediaItem(song.toMediaItem())
    }

    fun removeFromQueue(songId: Long) {
        val c = controller ?: return
        val idStr = songId.toString()
        for (i in 0 until c.mediaItemCount) {
            if (c.getMediaItemAt(i).mediaId == idStr) {
                c.removeMediaItem(i)
                return
            }
        }
    }

    // ---- Temporizador de sueño ----

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        PlaybackBridge.player?.volume = 1.0f
        val totalMs = minutes * 60_000L
        sleepTimerRemainingMs = totalMs
        sleepTimerAtEndOfTrack = false
        sleepTimerJob = viewModelScope.launch {
            var remaining = totalMs
            while (remaining > 0) {
                val step = minOf(remaining, 1000L)
                delay(step)
                remaining -= step
                sleepTimerRemainingMs = remaining
                if (remaining in 1..5000) {
                    val vol = (remaining / 5000.0).coerceIn(0.05, 1.0).toFloat()
                    PlaybackBridge.player?.volume = vol
                }
            }
            PlaybackBridge.player?.let { p ->
                p.pause()
                p.volume = 1.0f
            }
            sleepTimerRemainingMs = null
            sleepTimerJob = null
        }
    }

    @OptIn(UnstableApi::class)
    fun setSleepTimerEndOfTrack() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        sleepTimerRemainingMs = null
        sleepTimerAtEndOfTrack = true
        PlaybackBridge.player?.pauseAtEndOfMediaItems = true
    }

    @OptIn(UnstableApi::class)
    fun clearSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        sleepTimerRemainingMs = null
        sleepTimerAtEndOfTrack = false
        PlaybackBridge.player?.let { p ->
            p.pauseAtEndOfMediaItems = false
            p.volume = 1.0f
        }
    }

    override fun onCleared() {
        recordJob?.cancel()
        sleepTimerJob?.cancel()
        equalizer.release()
        saveSession()
        controller?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }

    private companion object {
        const val MAX_QUEUE = 300
        const val KEY_KNOWN = "known_folders"
        const val KEY_DISABLED = "disabled_folders"
        const val KEY_SESSION_IDS = "session_ids"
        const val KEY_SESSION_INDEX = "session_index"
        const val KEY_SESSION_POSITION = "session_position"
        const val KEY_SESSION_SHUFFLE = "session_shuffle"
        const val KEY_SESSION_REPEAT = "session_repeat"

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