package com.prisma.music.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.prisma.music.data.Song
import java.time.LocalTime

@Composable
fun HomeTab(
    vm: PlayerViewModel,
    bottomPadding: Dp,
    onOpenAlbum: (Album) -> Unit,
    onOpenArtist: (Artist) -> Unit
) {
    val library = vm.library
    val history = vm.userDataRepo.history
    val playCounts = vm.userDataRepo.playCounts
    val favorites = vm.userDataRepo.favorites

    // Mapa de canciones para resolver los ids del historial.
    val songMap = remember(library) { library.songs.associateBy { it.id } }

    val continueSong: Song? = remember(vm.current?.id, history.size, songMap) {
        vm.current ?: history.firstOrNull()?.let { songMap[it.songId] }
    }

    val recentlyAdded = remember(library.songs) {
        library.songs.sortedByDescending { it.dateAdded }.take(20)
    }
    val recentlyPlayed = remember(history, songMap) {
        history.mapNotNull { songMap[it.songId] }.distinctBy { it.id }.take(20)
    }
    val mostPlayed = remember(library.songs, playCounts) {
        library.songs
            .filter { (playCounts[it.id] ?: 0) > 0 }
            .sortedByDescending { playCounts[it.id] ?: 0 }
            .take(20)
    }
    val favoriteSongs = remember(library.songs, favorites) {
        library.songs.filter { it.id in favorites }.take(20)
    }

    val hour = remember { LocalTime.now().hour }
    val greeting = when (hour) {
        in 5..11 -> "Buenos días"
        in 12..19 -> "Buenas tardes"
        else -> "Buenas noches"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomPadding, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item(key = "greeting") {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.7f)
                )
                Text(
                    text = "Prisma",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        if (continueSong != null) {
            item(key = "continue") {
                ContinueCard(
                    song = continueSong,
                    onClick = { vm.play(listOf(continueSong), 0) }
                )
            }
        }

        if (recentlyAdded.isNotEmpty()) {
            item(key = "recent-header") { SectionHeader("Recién agregadas") }
            item(key = "recent-row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(recentlyAdded, key = { it.id }) { song ->
                        HomeSongCard(
                            song = song,
                            vm = vm,
                            onClick = { vm.play(recentlyAdded, recentlyAdded.indexOf(song)) }
                        )
                    }
                }
            }
        }

        if (recentlyPlayed.isNotEmpty()) {
            item(key = "recentlyplayed-header") { SectionHeader("Reproducidas recientemente") }
            item(key = "recentlyplayed-row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(recentlyPlayed, key = { it.id }) { song ->
                        HomeSongCard(
                            song = song,
                            vm = vm,
                            onClick = { vm.play(recentlyPlayed, recentlyPlayed.indexOf(song)) }
                        )
                    }
                }
            }
        }

        if (mostPlayed.isNotEmpty()) {
            item(key = "mostplayed-header") { SectionHeader("Más escuchadas") }
            item(key = "mostplayed-row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(mostPlayed, key = { it.id }) { song ->
                        HomeSongCard(
                            song = song,
                            vm = vm,
                            onClick = { vm.play(mostPlayed, mostPlayed.indexOf(song)) }
                        )
                    }
                }
            }
        }

        if (favoriteSongs.isNotEmpty()) {
            item(key = "fav-header") { SectionHeader("Favoritas") }
            item(key = "fav-row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(favoriteSongs, key = { it.id }) { song ->
                        HomeSongCard(
                            song = song,
                            vm = vm,
                            onClick = { vm.play(favoriteSongs, favoriteSongs.indexOf(song)) }
                        )
                    }
                }
            }
        }

        if (library.albums.isNotEmpty()) {
            item(key = "albums-header") { SectionHeader("Álbumes") }
            item(key = "albums-row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(library.albums.take(20), key = { it.id }) { album ->
                        HomeAlbumCard(album = album, onClick = { onOpenAlbum(album) })
                    }
                }
            }
        }

        if (library.artists.isNotEmpty()) {
            item(key = "artists-header") { SectionHeader("Artistas") }
            item(key = "artists-row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(library.artists.take(20), key = { it.name }) { artist ->
                        HomeArtistCard(artist = artist, onClick = { onOpenArtist(artist) })
                    }
                }
            }
        }

        if (library.songs.isEmpty() && vm.cacheLoaded && !vm.loading) {
            item(key = "empty") {
                Box(
                    Modifier.fillMaxWidth().padding(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Aún no hay canciones.\nRevisa tus carpetas en Ajustes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueCard(song: Song, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .pressScale(source, 0.97f)
            .glass(RoundedCornerShape(22.dp))
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Artwork(song, px = 300, modifier = Modifier.size(72.dp), corner = 14.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "Continuar escuchando",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.6f)
            )
            Text(
                text = song.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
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
        GlassIconButton(
            icon = Icons.Rounded.PlayArrow,
            contentDescription = "Reproducir",
            onClick = onClick,
            size = 52.dp,
            iconSize = 30.dp,
            active = true
        )
    }
}