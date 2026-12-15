package com.prisma.music.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.prisma.music.PlayerViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private sealed interface Detail {
    data class AlbumDetail(val id: Long) : Detail
    data class ArtistDetail(val name: String) : Detail
    data object Folders : Detail
}

private val audioPermission: String =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

private fun hasAudioPermission(context: android.content.Context): Boolean =
    ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED

@Composable
fun PrismaApp(vm: PlayerViewModel) {
    val context = LocalContext.current

    var granted by remember { mutableStateOf(hasAudioPermission(context)) }
    val permissionsToAsk = remember {
        buildList {
            add(audioPermission)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }.toTypedArray()
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        granted = hasAudioPermission(context)
    }

    LaunchedEffect(Unit) {
        vm.connect()
        if (!granted) launcher.launch(permissionsToAsk)
    }
    LaunchedEffect(granted) {
        if (granted) vm.loadLibrary()
    }

    if (!granted) {
        PermissionScreen(
            onRequest = { launcher.launch(permissionsToAsk) },
            onOpenSettings = {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                )
            }
        )
        return
    }

    var detail by remember { mutableStateOf<Detail?>(null) }
    var showPlayer by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Mientras el reproductor grande está abierto, actualizamos la posición cada medio segundo.
    LaunchedEffect(showPlayer, vm.isPlaying) {
        if (showPlayer) {
            while (vm.isPlaying) {
                vm.updatePosition()
                delay(500)
            }
            vm.updatePosition()
        }
    }

    BackHandler(enabled = showPlayer) { showPlayer = false }
    BackHandler(enabled = !showPlayer && detail != null) { detail = null }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val miniPlayerSpace = if (vm.current != null) 88.dp else 0.dp
    val bottomPadding = navBottom + miniPlayerSpace + 16.dp

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF07070C))
    ) {
        val heightPx = constraints.maxHeight.toFloat()
        val playerOffset = remember(heightPx) { Animatable(heightPx) }

        LaunchedEffect(showPlayer, heightPx) {
            playerOffset.animateTo(
                targetValue = if (showPlayer) 0f else heightPx,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
            )
        }

        // Contenido principal: se aleja y se oscurece un poco al abrir el reproductor.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val progress = 1f - (playerOffset.value / heightPx).coerceIn(0f, 1f)
                    scaleX = 1f - 0.06f * progress
                    scaleY = 1f - 0.06f * progress
                    alpha = 1f - 0.35f * progress
                }
        ) {
            AppBackground(Modifier.fillMaxSize())

            AnimatedContent(
                targetState = detail,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    if (targetState != null) {
                        (slideInHorizontally { it / 3 } + fadeIn()) togetherWith fadeOut()
                    } else {
                        fadeIn() togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
                    }
                },
                label = "screens"
            ) { shownDetail ->
                val library = vm.library
                val album = (shownDetail as? Detail.AlbumDetail)
                    ?.let { d -> library.albums.firstOrNull { it.id == d.id } }
                val artist = (shownDetail as? Detail.ArtistDetail)
                    ?.let { d -> library.artists.firstOrNull { it.name == d.name } }

                when {
                    shownDetail == Detail.Folders -> FoldersScreen(
                        vm = vm,
                        bottomPadding = bottomPadding,
                        onBack = { detail = null }
                    )
                    album != null -> DetailScreen(
                        title = album.name,
                        subtitle = album.artist,
                        songs = album.songs,
                        vm = vm,
                        bottomPadding = bottomPadding,
                        onBack = { detail = null }
                    )
                    artist != null -> DetailScreen(
                        title = artist.name,
                        subtitle = "${artist.songs.size} canciones",
                        songs = artist.songs,
                        vm = vm,
                        bottomPadding = bottomPadding,
                        onBack = { detail = null }
                    )
                    else -> HomeScreen(
                        vm = vm,
                        bottomPadding = bottomPadding,
                        onOpenAlbum = { detail = Detail.AlbumDetail(it.id) },
                        onOpenArtist = { detail = Detail.ArtistDetail(it.name) },
                        onOpenFolders = { detail = Detail.Folders }
                    )
                }
            }
        }

        // Mini reproductor de cristal
        val currentSong = vm.current
        AnimatedVisibility(
            visible = currentSong != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
            enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = 300f)) { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            if (currentSong != null) {
                MiniPlayer(
                    song = currentSong,
                    isPlaying = vm.isPlaying,
                    onTogglePlay = { vm.togglePlay() },
                    onNext = { vm.next() },
                    onOpen = { showPlayer = true }
                )
            }
        }

        // Reproductor grande: se desliza desde abajo y se puede arrastrar hacia abajo para cerrar.
        if (playerOffset.value < heightPx - 1f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .offset { IntOffset(0, playerOffset.value.roundToInt()) }
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta ->
                            scope.launch {
                                playerOffset.snapTo(
                                    (playerOffset.value + delta).coerceIn(0f, heightPx)
                                )
                            }
                        },
                        onDragStopped = { velocity ->
                            if (playerOffset.value > heightPx * 0.22f || velocity > 1800f) {
                                showPlayer = false
                            } else {
                                scope.launch {
                                    playerOffset.animateTo(
                                        0f,
                                        spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                                    )
                                }
                            }
                        }
                    )
            ) {
                PlayerScreen(vm = vm, onClose = { showPlayer = false })
            }
        }
    }
}

@Composable
private fun PermissionScreen(onRequest: () -> Unit, onOpenSettings: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        AppBackground(Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Prisma necesita acceso a tu música",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Solo lee las canciones guardadas en tu teléfono. No sube nada.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 16.dp)
            )
            GlassPillButton(
                text = "Dar permiso",
                icon = Icons.Rounded.MusicNote,
                onClick = onRequest,
                filled = true
            )
            Box(Modifier.padding(top = 12.dp)) {
                GlassPillButton(
                    text = "Abrir ajustes",
                    icon = Icons.Rounded.Settings,
                    onClick = onOpenSettings
                )
            }
        }
    }
}
