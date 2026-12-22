package com.prisma.music.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.prisma.music.PlayerViewModel
import com.prisma.music.data.Album
import com.prisma.music.data.Artist
import com.prisma.music.data.Song
import com.prisma.music.ui.theme.LocalAccent

fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

/** Contexto del menú de canción: normal o dentro de una playlist (permite quitar). */
sealed interface SongMenuContext {
    data object Normal : SongMenuContext
    data class InPlaylist(val playlistId: String) : SongMenuContext
}

@Composable
fun SongRow(
    song: Song,
    vm: PlayerViewModel,
    onClick: () -> Unit,
    menuContext: SongMenuContext = SongMenuContext.Normal
) {
    var menuOpen by remember { mutableStateOf(false) }
    val accent = LocalAccent.current
    val context = LocalContext.current
    val actions = LocalAppActions.current
    val isCurrent = vm.current?.id == song.id
    val isFav = vm.userDataRepo.isFavorite(song.id)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isCurrent) accent.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 0.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Artwork(song, px = 150, modifier = Modifier.size(48.dp), corner = 10.dp)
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
                text = "${song.artist} • ${song.album}",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.6f)
            )
        }
        Text(
            text = formatTime(song.durationMs),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.6f)
        )
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    Icons.Rounded.MoreVert,
                    contentDescription = "Más opciones",
                    tint = Color.White.copy(alpha = 0.8f)
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Reproducir siguiente") },
                    onClick = {
                        menuOpen = false
                        vm.playNext(song)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Añadir a la cola") },
                    onClick = {
                        menuOpen = false
                        vm.addToQueue(song)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Añadir a playlist") },
                    onClick = {
                        menuOpen = false
                        actions.addToPlaylist(song)
                    }
                )
                DropdownMenuItem(
                    text = { Text(if (isFav) "Quitar de favoritas" else "Añadir a favoritas") },
                    onClick = {
                        menuOpen = false
                        vm.userDataRepo.toggleFavorite(song.id)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Ir al álbum") },
                    onClick = {
                        menuOpen = false
                        actions.goToAlbum(song.albumId)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Ir al artista") },
                    onClick = {
                        menuOpen = false
                        actions.goToArtist(song.artist)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Información") },
                    onClick = {
                        menuOpen = false
                        actions.showInfo(song)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Compartir") },
                    onClick = {
                        menuOpen = false
                        try {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "audio/*"
                                putExtra(Intent.EXTRA_STREAM, song.uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "Compartir"))
                        } catch (_: Exception) {
                        }
                    }
                )
                if (menuContext is SongMenuContext.InPlaylist) {
                    DropdownMenuItem(
                        text = { Text("Quitar de la playlist") },
                        onClick = {
                            menuOpen = false
                            vm.userDataRepo.removeFromPlaylist(menuContext.playlistId, song.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun PlayShuffleRow(onPlay: () -> Unit, onShuffle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassPillButton(
            text = "Reproducir",
            icon = Icons.Rounded.PlayArrow,
            onClick = onPlay,
            modifier = Modifier.weight(1f),
            filled = true
        )
        GlassPillButton(
            text = "Aleatorio",
            icon = Icons.Rounded.Shuffle,
            onClick = onShuffle,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun SongList(
    songs: List<Song>,
    vm: PlayerViewModel,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    menuContext: SongMenuContext = SongMenuContext.Normal
) {
    LazyColumn(modifier = modifier, contentPadding = PaddingValues(bottom = bottomPadding)) {
        item(key = "play-row", contentType = "controls") {
            PlayShuffleRow(
                onPlay = { vm.play(songs, 0) },
                onShuffle = { vm.playShuffled(songs) }
            )
        }
        itemsIndexed(
            items = songs,
            key = { _, song -> song.id },
            contentType = { _, _ -> "song" }
        ) { index, song ->
            SongRow(
                song = song,
                vm = vm,
                onClick = { vm.play(songs, index) },
                menuContext = menuContext
            )
        }
    }
}

@Composable
fun MiniPlayer(
    song: Song,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .pressScale(source, 0.97f)
            .glass(RoundedCornerShape(30.dp), base = Color(0xE6101018), strength = 0.9f)
            .clickable(interactionSource = source, indication = null, onClick = onOpen)
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Artwork(song, px = 150, modifier = Modifier.size(48.dp), corner = 14.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White
            )
            Text(
                text = song.artist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.65f)
            )
        }
        IconButton(onClick = onTogglePlay) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                tint = Color.White
            )
        }
        IconButton(onClick = onNext) {
            Icon(Icons.Rounded.SkipNext, contentDescription = "Siguiente", tint = Color.White)
        }
    }
}

@Composable
fun GlassTabs(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val accent = LocalAccent.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .glass(RoundedCornerShape(28.dp))
            .padding(4.dp)
    ) {
        tabs.forEachIndexed { index, title ->
            val active = index == selected
            val tabBackground by androidx.compose.animation.animateColorAsState(
                targetValue = if (active) accent.copy(alpha = 0.38f) else Color.Transparent,
                animationSpec = androidx.compose.animation.core.spring(
                    stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                ),
                label = "tabBackground"
            )
            val textColor by androidx.compose.animation.animateColorAsState(
                targetValue = if (active) Color.White else Color.White.copy(alpha = 0.65f),
                label = "tabText"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(tabBackground)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(index) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    color = textColor,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AlbumGrid(
    albums: List<Album>,
    bottomPadding: Dp,
    onOpen: (Album) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        items(
            items = albums,
            key = { it.id },
            contentType = { "album" }
        ) { album ->
            val source = remember { MutableInteractionSource() }
            Column(
                Modifier
                    .pressScale(source, 0.96f)
                    .clickable(interactionSource = source, indication = null) { onOpen(album) }
            ) {
                Artwork(
                    song = album.songs.first(),
                    px = 400,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    corner = 18.dp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = album.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
                Text(
                    text = album.artist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
fun ArtistList(artists: List<Artist>, bottomPadding: Dp, onOpen: (Artist) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(top = 4.dp, bottom = bottomPadding)) {
        items(
            items = artists,
            key = { it.name },
            contentType = { "artist" }
        ) { artist ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(artist) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Artwork(
                    song = artist.songs.first(),
                    px = 150,
                    modifier = Modifier.size(56.dp),
                    corner = 28.dp
                )
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = artist.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White
                    )
                    Text(
                        text = "${artist.songs.size} canciones",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

// ---- Barra de navegación inferior ----

data class BottomNavItem(
    val key: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun BottomNavBar(
    items: List<BottomNavItem>,
    selectedKey: String,
    onSelect: (String) -> Unit
) {
    val accent = LocalAccent.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .glass(RoundedCornerShape(28.dp))
    ) {
        items.forEach { item ->
            val active = item.key == selectedKey
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(item.key) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    tint = if (active) accent else Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) accent else Color.White.copy(alpha = 0.6f),
                    maxLines = 1
                )
            }
        }
    }
}

// ---- Tarjetas horizontales para las filas de Inicio ----

@Composable
fun HomeSongCard(
    song: Song,
    vm: PlayerViewModel,
    onClick: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .width(140.dp)
            .pressScale(source, 0.96f)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
    ) {
        Artwork(
            song = song,
            px = 300,
            modifier = Modifier.width(140.dp).height(140.dp),
            corner = 16.dp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = song.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White
        )
        Text(
            text = song.artist,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.6f)
        )
    }
}

@Composable
fun HomeAlbumCard(album: Album, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .width(140.dp)
            .pressScale(source, 0.96f)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
    ) {
        Artwork(
            song = album.songs.first(),
            px = 300,
            modifier = Modifier.width(140.dp).height(140.dp),
            corner = 16.dp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = album.name,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White
        )
        Text(
            text = album.artist,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.6f)
        )
    }
}

@Composable
fun HomeArtistCard(artist: Artist, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .width(110.dp)
            .pressScale(source, 0.96f)
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Artwork(
            song = artist.songs.first(),
            px = 250,
            modifier = Modifier.size(110.dp),
            corner = 55.dp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = artist.name,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = Color.White,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}