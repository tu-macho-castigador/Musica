package com.prisma.music.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.prisma.music.PlayerViewModel
import com.prisma.music.data.Song
import com.prisma.music.ui.theme.LocalAccent
import com.prisma.music.ui.theme.LocalReduceAnimations

@Composable
fun PlayerScreen(vm: PlayerViewModel, onClose: () -> Unit) {
    val song = vm.current
    var showQueue by remember { mutableStateOf(false) }
    val reduceAnimations = LocalReduceAnimations.current
    val contentSpec: FiniteAnimationSpec<Float> =
        if (reduceAnimations) snap<Float>() else tween<Float>(260)

    Box(Modifier.fillMaxSize().background(Color(0xFF07070C))) {
        BlurredArtworkBackground(song, Modifier.fillMaxSize())
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.30f),
                            Color.Black.copy(alpha = 0.55f),
                            Color.Black.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 8.dp, bottom = 4.dp)
                    .size(width = 40.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.35f))
            )

            // Barra superior: cerrar, velocidad, temporizador, cola
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Cerrar",
                    onClick = onClose,
                    size = 44.dp,
                    iconSize = 26.dp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SpeedChip(vm)
                    Spacer(Modifier.width(8.dp))
                    SleepTimerButton(vm)
                    Spacer(Modifier.width(8.dp))
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Cola de reproducción",
                        onClick = { showQueue = !showQueue },
                        size = 44.dp,
                        iconSize = 22.dp,
                        active = showQueue
                    )
                }
            }

            // Indicador del temporizador de sueño (composable aislado:
            // solo él se recompone cada segundo cuando el temporizador está activo).
            SleepTimerIndicator(
                vm = vm,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            ) {
                Crossfade(
                    targetState = showQueue,
                    modifier = Modifier.fillMaxSize(),
                    animationSpec = contentSpec,
                    label = "queueOrArt"
                ) { queueVisible ->
                    if (queueVisible) QueueList(vm) else ArtworkCard(vm, song)
                }
            }

            // Título, artista y corazón (favorita)
            Crossfade(
                targetState = song,
                modifier = Modifier.fillMaxWidth(),
                animationSpec = contentSpec,
                label = "titles"
            ) { shown ->
                val isFav = shown != null && vm.userDataRepo.isFavorite(shown.id)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = shown?.title ?: "",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = shown?.artist ?: "",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                    if (shown != null) {
                        GlassIconButton(
                            icon = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFav) "Quitar de favoritas" else "Añadir a favoritas",
                            onClick = { vm.userDataRepo.toggleFavorite(shown.id) },
                            size = 48.dp,
                            iconSize = 24.dp,
                            active = isFav
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            ProgressSection(vm = vm, onSeek = { vm.seekTo(it) })

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.Shuffle,
                    contentDescription = "Aleatorio",
                    onClick = { vm.toggleShuffle() },
                    size = 48.dp,
                    active = vm.shuffle
                )
                IconButton(onClick = { vm.previous() }, modifier = Modifier.size(60.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Anterior",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }
                GlassIconButton(
                    icon = if (vm.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (vm.isPlaying) "Pausar" else "Reproducir",
                    onClick = { vm.togglePlay() },
                    size = 80.dp,
                    iconSize = 44.dp,
                    active = true
                )
                IconButton(onClick = { vm.next() }, modifier = Modifier.size(60.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Siguiente",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }
                GlassIconButton(
                    icon = if (vm.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne
                    else Icons.Rounded.Repeat,
                    contentDescription = "Repetir",
                    onClick = { vm.cycleRepeat() },
                    size = 48.dp,
                    active = vm.repeatMode != Player.REPEAT_MODE_OFF
                )
            }
        }
    }
}

/**
 * Indicador del temporizador de sueño.
 *
 * Aislado en su propio composable: solo él se recompone cada segundo
 * mientras el temporizador está activo. Antes, el `if (sleepTimerRemainingMs != null)`
 * estaba en `PlayerScreen`, lo que recomponeaba TODA la pantalla cada segundo.
 */
@Composable
private fun SleepTimerIndicator(vm: PlayerViewModel, modifier: Modifier = Modifier) {
    val remainingMs = vm.sleepTimerRemainingMs
    val atEnd = vm.sleepTimerAtEndOfTrack
    val accent = LocalAccent.current

    if (remainingMs == null && !atEnd) return

    val label = if (remainingMs != null) {
        "Se detiene en ${formatTime(remainingMs)}"
    } else {
        "Se detiene al final de la canción"
    }

    Row(
        modifier = modifier
            .padding(top = 8.dp)
            .glass(RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Bedtime,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White
        )
    }
}

/** Chip que muestra la velocidad actual y permite cambiarla. */
@Composable
private fun SpeedChip(vm: PlayerViewModel) {
    var menuOpen by remember { mutableStateOf(false) }
    val current = vm.settingsRepo.playbackSpeed
    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    Box {
        Row(
            modifier = Modifier
                .glass(RoundedCornerShape(50))
                .clickable { menuOpen = true }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Speed,
                contentDescription = "Velocidad",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "${"%.2f".format(current)}x",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            speeds.forEach { speed ->
                DropdownMenuItem(
                    text = { Text("${"%.2f".format(speed)}x") },
                    onClick = {
                        menuOpen = false
                        vm.settingsRepo.setPlaybackSpeed(speed)
                        vm.applyPlaybackSettings()
                    }
                )
            }
        }
    }
}

/**
 * Botón que abre el menú del temporizador de sueño.
 *
 * `active` se calcula con `derivedStateOf`: aunque `sleepTimerRemainingMs`
 * cambie cada segundo, `derivedStateOf` solo notifica cuando el resultado
 * (activo/inactivo) cambia. Así este botón NO se recompone cada segundo.
 */
@Composable
private fun SleepTimerButton(vm: PlayerViewModel) {
    var menuOpen by remember { mutableStateOf(false) }
    val minutes = listOf(5, 10, 15, 30, 45, 60)
    val active by remember {
        derivedStateOf {
            vm.sleepTimerRemainingMs != null || vm.sleepTimerAtEndOfTrack
        }
    }

    Box {
        GlassIconButton(
            icon = Icons.Rounded.Bedtime,
            contentDescription = "Temporizador de sueño",
            onClick = { menuOpen = true },
            size = 44.dp,
            iconSize = 22.dp,
            active = active
        )
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            minutes.forEach { mins ->
                DropdownMenuItem(
                    text = { Text("$mins minutos") },
                    onClick = {
                        menuOpen = false
                        vm.setSleepTimerMinutes(mins)
                    }
                )
            }
            DropdownMenuItem(
                text = { Text("Al terminar la canción") },
                onClick = {
                    menuOpen = false
                    vm.setSleepTimerEndOfTrack()
                }
            )
            if (active) {
                DropdownMenuItem(
                    text = { Text("Quitar temporizador") },
                    onClick = {
                        menuOpen = false
                        vm.clearSleepTimer()
                    }
                )
            }
        }
    }
}

@Composable
private fun ProgressSection(vm: PlayerViewModel, onSeek: (Long) -> Unit) {
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    val accent = LocalAccent.current

    val position = vm.positionMs
    val duration = vm.durationMs
    val maxValue = duration.coerceAtLeast(1L).toFloat()
    val sliderValue = if (dragging) dragValue else position.toFloat()

    Column {
        Slider(
            value = sliderValue.coerceIn(0f, maxValue),
            onValueChange = {
                dragging = true
                dragValue = it
            },
            onValueChangeFinished = {
                onSeek(dragValue.toLong())
                dragging = false
            },
            valueRange = 0f..maxValue,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
            )
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = formatTime(sliderValue.toLong()),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.65f)
            )
            Text(
                text = formatTime(duration),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.65f)
            )
        }
    }
}

@Composable
private fun ArtworkCard(vm: PlayerViewModel, song: Song?) {
    val accent = LocalAccent.current
    val reduceAnimations = LocalReduceAnimations.current
    val scaleSpec: FiniteAnimationSpec<Float> =
        if (reduceAnimations) snap<Float>()
        else spring<Float>(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow)
    val scale by animateFloatAsState(
        targetValue = if (vm.isPlaying) 1f else 0.84f,
        animationSpec = scaleSpec,
        label = "artworkScale"
    )
    val artworkSpec: FiniteAnimationSpec<Float> =
        if (reduceAnimations) snap<Float>() else tween<Float>(450)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Crossfade(
            targetState = song,
            animationSpec = artworkSpec,
            label = "artwork"
        ) { shown ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .shadow(
                        elevation = 28.dp,
                        shape = RoundedCornerShape(28.dp),
                        clip = false,
                        ambientColor = accent,
                        spotColor = accent
                    )
            ) {
                Artwork(shown, px = 900, modifier = Modifier.fillMaxSize(), corner = 28.dp)
            }
        }
    }
}

@Composable
private fun QueueList(vm: PlayerViewModel) {
    val listState = rememberLazyListState()
    val accent = LocalAccent.current
    LaunchedEffect(Unit) {
        if (vm.queue.isNotEmpty()) {
            listState.scrollToItem(vm.queueIndex.coerceIn(0, vm.queue.size - 1))
        }
    }
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .glass(RoundedCornerShape(28.dp)),
        contentPadding = PaddingValues(12.dp)
    ) {
        itemsIndexed(
            items = vm.queue,
            key = { index, song -> "${song.id}_$index" },
            contentType = { _, _ -> "queue-item" }
        ) { index, song ->
            val isCurrent = index == vm.queueIndex
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isCurrent) accent.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable { vm.playQueueIndex(index) }
                    .padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Artwork(song, px = 150, modifier = Modifier.size(44.dp), corner = 10.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isCurrent) accent else Color.White
                    )
                    Text(
                        text = song.artist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
                IconButton(
                    onClick = { vm.removeFromQueue(song.id) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Quitar de la cola",
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}