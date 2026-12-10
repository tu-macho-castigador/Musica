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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.prisma.music.PlayerViewModel
import kotlinx.coroutines.delay

private sealed interface Detail {
    data class AlbumDetail(val id: Long) : Detail
    data class ArtistDetail(val name: String) : Detail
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
    val miniPlayerSpace = if (vm.current != null) 84.dp else 0.dp
    val bottomPadding = navBottom + miniPlayerSpace + 16.dp

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val library = vm.library
        val currentDetail = detail
        val album = (currentDetail as? Detail.AlbumDetail)
            ?.let { d -> library.albums.firstOrNull { it.id == d.id } }
        val artist = (currentDetail as? Detail.ArtistDetail)
            ?.let { d -> library.artists.firstOrNull { it.name == d.name } }

        when {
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
                onOpenArtist = { detail = Detail.ArtistDetail(it.name) }
            )
        }

        vm.current?.let { song ->
            MiniPlayer(
                song = song,
                isPlaying = vm.isPlaying,
                onTogglePlay = { vm.togglePlay() },
                onNext = { vm.next() },
                onOpen = { showPlayer = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            )
        }

        AnimatedVisibility(
            visible = showPlayer,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            PlayerScreen(vm = vm, onClose = { showPlayer = false })
        }
    }
}

@Composable
private fun PermissionScreen(onRequest: () -> Unit, onOpenSettings: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Prisma necesita acceso a tu música",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Solo lee las canciones guardadas en tu teléfono. No usa internet ni sube nada.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 16.dp)
        )
        Button(onClick = onRequest) { Text("Dar permiso") }
        OutlinedButton(onClick = onOpenSettings, modifier = Modifier.padding(top = 8.dp)) {
            Text("Abrir ajustes")
        }
    }
}
