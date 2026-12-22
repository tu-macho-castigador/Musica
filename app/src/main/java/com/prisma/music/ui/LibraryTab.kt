package com.prisma.music.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.prisma.music.PlayerViewModel
import com.prisma.music.data.Album
import com.prisma.music.data.Artist
import com.prisma.music.data.Playlist
import com.prisma.music.data.Song

enum class SongSort(val label: String) {
    TITLE("Título"),
    ARTIST("Artista"),
    ALBUM("Álbum"),
    DATE_ADDED("Fecha agregada"),
    DURATION("Duración")
}

fun List<Song>.sortedBy(sort: SongSort): List<Song> = when (sort) {
    SongSort.TITLE -> sortedBy { it.title.lowercase() }
    SongSort.ARTIST -> sortedBy { it.artist.lowercase() }
    SongSort.ALBUM -> sortedBy { it.album.lowercase() }
    SongSort.DATE_ADDED -> sortedByDescending { it.dateAdded }
    SongSort.DURATION -> sortedByDescending { it.durationMs }
}

@Composable
fun LibraryTab(
    vm: PlayerViewModel,
    bottomPadding: Dp,
    onOpenAlbum: (Album) -> Unit,
    onOpenArtist: (Artist) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit
) {
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    // Empieza con el orden elegido en Ajustes; si el usuario lo cambia ahí, se vuelve a aplicar.
    var sortName by rememberSaveable(vm.settingsRepo.defaultSort) {
        mutableStateOf(
            when (vm.settingsRepo.defaultSort) {
                "artist" -> SongSort.ARTIST.name
                "album" -> SongSort.ALBUM.name
                "date_added" -> SongSort.DATE_ADDED.name
                "duration" -> SongSort.DURATION.name
                else -> SongSort.TITLE.name
            }
        )
    }
    val sort = SongSort.entries.firstOrNull { it.name == sortName } ?: SongSort.TITLE
    var sortMenuOpen by remember { mutableStateOf(false) }

    val library = vm.library
    val favorites = vm.userDataRepo.favorites

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Biblioteca",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            if (tabIndex == 0) {
                Box {
                    IconButton(onClick = { sortMenuOpen = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Sort,
                            contentDescription = "Ordenar",
                            tint = Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuOpen,
                        onDismissRequest = { sortMenuOpen = false }
                    ) {
                        SongSort.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    sortMenuOpen = false
                                    sortName = option.name
                                }
                            )
                        }
                    }
                }
            }
        }

        GlassTabs(
            tabs = listOf("Canciones", "Álbumes", "Artistas", "Favoritas", "Playlists"),
            selected = tabIndex,
            onSelect = { tabIndex = it }
        )

        Crossfade(
            targetState = tabIndex,
            animationSpec = tween(220),
            modifier = Modifier.fillMaxSize(),
            label = "libraryTabs"
        ) { current ->
            when (current) {
                0 -> {
                    val sorted = remember(library.songs, sort) { library.songs.sortedBy(sort) }
                    if (sorted.isEmpty()) {
                        EmptyMessage("No hay canciones todavía.")
                    } else {
                        SongList(sorted, vm, bottomPadding)
                    }
                }
                1 -> {
                    if (library.albums.isEmpty()) EmptyMessage("No hay álbumes.")
                    else AlbumGrid(library.albums, bottomPadding, onOpenAlbum)
                }
                2 -> {
                    if (library.artists.isEmpty()) EmptyMessage("No hay artistas.")
                    else ArtistList(library.artists, bottomPadding, onOpenArtist)
                }
                3 -> {
                    val favSongs = remember(library.songs, favorites) {
                        library.songs.filter { it.id in favorites }
                    }
                    if (favSongs.isEmpty()) {
                        EmptyMessage("Aún no has marcado favoritas.")
                    } else {
                        SongList(favSongs, vm, bottomPadding)
                    }
                }
                else -> PlaylistsPane(vm, bottomPadding, onOpenPlaylist)
            }
        }
    }
}

@Composable
private fun EmptyMessage(text: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text = text, color = Color.White.copy(alpha = 0.7f))
    }
}

@Composable
private fun PlaylistsPane(
    vm: PlayerViewModel,
    bottomPadding: Dp,
    onOpenPlaylist: (Playlist) -> Unit
) {
    val playlists = vm.userDataRepo.playlists
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.End
        ) {
            GlassPillButton(
                text = "Nueva playlist",
                icon = Icons.Rounded.MoreVert,
                onClick = {
                    vm.userDataRepo.createPlaylist("Playlist ${playlists.size + 1}")
                }
            )
        }
        if (playlists.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = "Aún no tienes playlists.\nCrea una y añade canciones desde el menú de cada canción.",
                    color = Color.White.copy(alpha = 0.7f)
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(playlists, key = { it.id }) { playlist ->
                    PlaylistRow(
                        playlist = playlist,
                        onOpen = { onOpenPlaylist(playlist) },
                        onDelete = { vm.userDataRepo.deletePlaylist(playlist.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaylistRow(
    playlist: Playlist,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .glass(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White
            )
            Text(
                text = "${playlist.songIds.size} canciones",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.6f)
            )
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Opciones", tint = Color.White)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Borrar playlist") },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    }
                )
            }
        }
    }
}