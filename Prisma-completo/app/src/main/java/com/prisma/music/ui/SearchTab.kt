package com.prisma.music.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.prisma.music.PlayerViewModel
import com.prisma.music.data.Album
import com.prisma.music.data.Artist
import com.prisma.music.data.Song

@Composable
fun SearchTab(
    vm: PlayerViewModel,
    bottomPadding: Dp,
    onOpenAlbum: (Album) -> Unit,
    onOpenArtist: (Artist) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val library = vm.library
    val trimmed = query.trim()

    val matchedSongs = remember(trimmed, library.songs) {
        if (trimmed.isEmpty()) emptyList()
        else library.songs.filter {
            SearchUtils.matches(trimmed, it.title) ||
                SearchUtils.matches(trimmed, it.artist) ||
                SearchUtils.matches(trimmed, it.album)
        }.take(50)
    }
    val matchedAlbums = remember(trimmed, library.albums) {
        if (trimmed.isEmpty()) emptyList()
        else library.albums.filter {
            SearchUtils.matches(trimmed, it.name) || SearchUtils.matches(trimmed, it.artist)
        }.take(20)
    }
    val matchedArtists = remember(trimmed, library.artists) {
        if (trimmed.isEmpty()) emptyList()
        else library.artists.filter {
            SearchUtils.matches(trimmed, it.name)
        }.take(20)
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Buscar canciones, álbumes, artistas") },
                singleLine = true,
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.6f))
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Borrar", tint = Color.White.copy(alpha = 0.7f))
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = RoundedCornerShape(28.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.White.copy(alpha = 0.5f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Color.White
                )
            )
        }

        if (trimmed.isEmpty()) {
            RecentSearches(
                vm = vm,
                bottomPadding = bottomPadding,
                onPick = { query = it }
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (matchedSongs.isEmpty() && matchedAlbums.isEmpty() && matchedArtists.isEmpty()) {
                    item(key = "empty") {
                        Box(
                            Modifier.fillMaxWidth().padding(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No se encontró nada para \"$trimmed\".",
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
                if (matchedSongs.isNotEmpty()) {
                    item(key = "songs-header") { SearchSectionHeader("Canciones") }
                    items(matchedSongs, key = { "s-${it.id}" }) { song ->
                        SongRow(
                            song = song,
                            vm = vm,
                            onClick = {
                                vm.userDataRepo.addRecentSearch(trimmed)
                                vm.play(matchedSongs, matchedSongs.indexOf(song))
                            }
                        )
                    }
                }
                if (matchedAlbums.isNotEmpty()) {
                    item(key = "albums-header") { SearchSectionHeader("Álbumes") }
                    items(matchedAlbums, key = { "a-${it.id}" }) { album ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAlbum(album) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Artwork(album.songs.first(), px = 150, modifier = Modifier.width(48.dp).height(48.dp), corner = 10.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(album.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(album.artist, color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                if (matchedArtists.isNotEmpty()) {
                    item(key = "artists-header") { SearchSectionHeader("Artistas") }
                    items(matchedArtists, key = { "ar-${it.name}" }) { artist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenArtist(artist) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Artwork(artist.songs.first(), px = 150, modifier = Modifier.width(48.dp).height(48.dp), corner = 24.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(artist.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${artist.songs.size} canciones", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = Color.White,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun RecentSearches(
    vm: PlayerViewModel,
    bottomPadding: Dp,
    onPick: (String) -> Unit
) {
    val searches = vm.userDataRepo.recentSearches
    if (searches.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(
                text = "Escribe para buscar en tu biblioteca.",
                color = Color.White.copy(alpha = 0.7f)
            )
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(bottom = bottomPadding)) {
        item(key = "header") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Búsquedas recientes",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { vm.userDataRepo.clearRecentSearches() }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Borrar historial", tint = Color.White.copy(alpha = 0.7f))
                }
            }
        }
        items(searches, key = { it }) { s ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(s) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.6f))
                Spacer(Modifier.width(12.dp))
                Text(s, color = Color.White)
            }
        }
    }
}