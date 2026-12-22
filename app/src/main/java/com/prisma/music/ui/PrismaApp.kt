package com.prisma.music.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.prisma.music.PlayerViewModel
import com.prisma.music.data.Album
import com.prisma.music.data.Artist
import com.prisma.music.data.Playlist
import com.prisma.music.data.Song
import com.prisma.music.ui.theme.LocalReduceAnimations
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class Tab { HOME, LIBRARY, SEARCH, SETTINGS }

private sealed interface Detail {
    data class AlbumDetail(val id: Long) : Detail
    data class ArtistDetail(val name: String) : Detail
    data class PlaylistDetail(val id: String) : Detail
    data object Folders : Detail
    data object Equalizer : Detail
}

class AppActions(
    val addToPlaylist: (Song) -> Unit,
    val showInfo: (Song) -> Unit,
    val goToAlbum: (Long) -> Unit,
    val goToArtist: (String) -> Unit
)

val LocalAppActions = compositionLocalOf<AppActions> {
    error("LocalAppActions no está provisto")
}

private val audioPermission: String =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

private fun hasAudioPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED

@Composable
fun PrismaApp(vm: PlayerViewModel) {
    val context = LocalContext.current
    val settings = vm.settingsRepo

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

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                granted = hasAudioPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        vm.connect()
        vm.loadLibrary()
    }
    LaunchedEffect(granted) {
        if (granted) vm.loadLibrary()
    }

    if (!settings.hasSeenWelcome) {
        WelcomeScreen(
            onFinish = { settings.setHasSeenWelcome(true) },
            onRequestPermission = { launcher.launch(permissionsToAsk) }
        )
        return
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

    MainContent(vm)
}

@Composable
private fun MainContent(vm: PlayerViewModel) {
    var tabOrdinal by rememberSaveable { mutableIntStateOf(0) }
    val tab = Tab.entries[tabOrdinal]
    var detail by remember { mutableStateOf<Detail?>(null) }
    var showPlayer by remember { mutableStateOf(false) }
    var pendingPlaylistSong by remember { mutableStateOf<Song?>(null) }
    var pendingInfoSong by remember { mutableStateOf<Song?>(null) }
    val scope = rememberCoroutineScope()
    val reduceAnim = LocalReduceAnimations.current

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
    val miniHeight = if (vm.current != null) 80.dp else 0.dp
    val bottomPadding = navBottom + 80.dp + miniHeight + 8.dp

    val appActions = remember {
        AppActions(
            addToPlaylist = { song -> pendingPlaylistSong = song },
            showInfo = { song -> pendingInfoSong = song },
            goToAlbum = { id -> detail = Detail.AlbumDetail(id) },
            goToArtist = { name -> detail = Detail.ArtistDetail(name) }
        )
    }

    val navItems = remember {
        listOf(
            BottomNavItem("HOME", "Inicio", Icons.Rounded.Home),
            BottomNavItem("LIBRARY", "Biblioteca", Icons.Rounded.LibraryMusic),
            BottomNavItem("SEARCH", "Buscar", Icons.Rounded.Search),
            BottomNavItem("SETTINGS", "Ajustes", Icons.Rounded.Settings)
        )
    }

    CompositionLocalProvider(LocalAppActions provides appActions) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .background(Color(0xFF07070C))
        ) {
            val heightPx = constraints.maxHeight.toFloat()
            val playerOffset = remember(heightPx) { Animatable(heightPx) }

            LaunchedEffect(showPlayer, heightPx, reduceAnim) {
                val target = if (showPlayer) 0f else heightPx
                if (reduceAnim) {
                    playerOffset.snapTo(target)
                } else {
                    playerOffset.animateTo(
                        targetValue = target,
                        animationSpec = spring(
                            dampingRatio = 0.86f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
            }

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

                val holder = rememberSaveableStateHolder()
                val currentDetail = detail
                if (currentDetail != null) {
                    DetailContent(
                        detail = currentDetail,
                        vm = vm,
                        bottomPadding = bottomPadding,
                        onClose = { detail = null }
                    )
                } else {
                    holder.SaveableStateProvider(tab.name) {
                        when (tab) {
                            Tab.HOME -> HomeTab(
                                vm = vm,
                                bottomPadding = bottomPadding,
                                onOpenAlbum = { album: Album ->
                                    detail = Detail.AlbumDetail(album.id)
                                },
                                onOpenArtist = { artist: Artist ->
                                    detail = Detail.ArtistDetail(artist.name)
                                }
                            )
                            Tab.LIBRARY -> LibraryTab(
                                vm = vm,
                                bottomPadding = bottomPadding,
                                onOpenAlbum = { album ->
                                    detail = Detail.AlbumDetail(album.id)
                                },
                                onOpenArtist = { artist ->
                                    detail = Detail.ArtistDetail(artist.name)
                                },
                                onOpenPlaylist = { pl ->
                                    detail = Detail.PlaylistDetail(pl.id)
                                }
                            )
                            Tab.SEARCH -> SearchTab(
                                vm = vm,
                                bottomPadding = bottomPadding,
                                onOpenAlbum = { album ->
                                    detail = Detail.AlbumDetail(album.id)
                                },
                                onOpenArtist = { artist ->
                                    detail = Detail.ArtistDetail(artist.name)
                                }
                            )
                            Tab.SETTINGS -> SettingsTab(
                                vm = vm,
                                bottomPadding = bottomPadding,
                                onOpenFolders = { detail = Detail.Folders },
                                onOpenEqualizer = { detail = Detail.Equalizer }
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            ) {
                val currentSong = vm.current
                AnimatedVisibility(
                    visible = currentSong != null,
                    enter = slideInVertically(
                        spring(dampingRatio = 0.8f, stiffness = 300f)
                    ) { it } + fadeIn(),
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
                BottomNavBar(
                    items = navItems,
                    selectedKey = tab.name,
                    onSelect = { key ->
                        detail = null
                        tabOrdinal = Tab.entries.indexOfFirst { it.name == key }.coerceAtLeast(0)
                    }
                )
            }

            val playerVisible by remember(heightPx) {
                derivedStateOf { playerOffset.value < heightPx - 1f }
            }
            if (playerVisible) {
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
                                            spring(
                                                dampingRatio = 0.86f,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                    }
                                }
                            }
                        )
                ) {
                    PlayerScreen(vm = vm, onClose = { showPlayer = false })
                }
            }

            pendingPlaylistSong?.let { song ->
                PlaylistPickerDialog(
                    song = song,
                    vm = vm,
                    onDismiss = { pendingPlaylistSong = null }
                )
            }
            pendingInfoSong?.let { song ->
                SongInfoDialog(
                    song = song,
                    onDismiss = { pendingInfoSong = null }
                )
            }
        }
    }
}

@Composable
private fun DetailContent(
    detail: Detail,
    vm: PlayerViewModel,
    bottomPadding: Dp,
    onClose: () -> Unit
) {
    val library = vm.library
    when (detail) {
        Detail.Folders -> FoldersScreen(
            vm = vm,
            bottomPadding = bottomPadding,
            onBack = onClose
        )
        Detail.Equalizer -> EqualizerScreen(
            vm = vm,
            bottomPadding = bottomPadding,
            onBack = onClose
        )
        is Detail.AlbumDetail -> {
            val album = library.albums.firstOrNull { it.id == detail.id }
            if (album == null) LaunchedEffect(detail) { onClose() }
            else DetailScreen(
                title = album.name,
                subtitle = album.artist,
                songs = album.songs,
                vm = vm,
                bottomPadding = bottomPadding,
                onBack = onClose
            )
        }
        is Detail.ArtistDetail -> {
            val artist = library.artists.firstOrNull { it.name == detail.name }
            if (artist == null) LaunchedEffect(detail) { onClose() }
            else DetailScreen(
                title = artist.name,
                subtitle = "${artist.songs.size} canciones",
                songs = artist.songs,
                vm = vm,
                bottomPadding = bottomPadding,
                onBack = onClose
            )
        }
        is Detail.PlaylistDetail -> {
            val playlist = vm.userDataRepo.playlists.firstOrNull { it.id == detail.id }
            if (playlist == null) LaunchedEffect(detail) { onClose() }
            else PlaylistDetailScreen(
                playlist = playlist,
                vm = vm,
                bottomPadding = bottomPadding,
                onBack = onClose
            )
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
