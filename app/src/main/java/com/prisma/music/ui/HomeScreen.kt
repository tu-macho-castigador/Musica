package com.prisma.music.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.prisma.music.PlayerViewModel
import com.prisma.music.data.Album
import com.prisma.music.data.Artist
import com.prisma.music.ui.theme.LocalAccent

@Composable
fun HomeScreen(
    vm: PlayerViewModel,
    bottomPadding: Dp,
    onOpenAlbum: (Album) -> Unit,
    onOpenArtist: (Artist) -> Unit,
    onOpenFolders: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    val library = vm.library

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Prisma",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            GlassIconButton(
                icon = Icons.Rounded.Folder,
                contentDescription = "Carpetas",
                onClick = onOpenFolders,
                size = 44.dp,
                iconSize = 22.dp
            )
            Spacer(Modifier.width(10.dp))
            GlassIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = "Actualizar biblioteca",
                onClick = { vm.loadLibrary() },
                size = 44.dp,
                iconSize = 22.dp
            )
        }

        GlassTabs(
            tabs = listOf("Canciones", "Álbumes", "Artistas"),
            selected = tab,
            onSelect = { tab = it }
        )

        when {
            vm.loading && library.songs.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = LocalAccent.current)
                }
            }
            library.songs.isEmpty() -> {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No hay canciones para mostrar.\nRevisa que tus carpetas estén activadas.",
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            }
            else -> {
                Crossfade(
                    targetState = tab,
                    animationSpec = tween(220),
                    modifier = Modifier.fillMaxSize(),
                    label = "tabs"
                ) { current ->
                    when (current) {
                        0 -> SongList(library.songs, vm, bottomPadding)
                        1 -> AlbumGrid(library.albums, bottomPadding, onOpenAlbum)
                        else -> ArtistList(library.artists, bottomPadding, onOpenArtist)
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassTabs(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit) {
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
            val tabBackground by animateColorAsState(
                targetValue = if (active) accent.copy(alpha = 0.38f) else Color.Transparent,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "tabBackground"
            )
            val textColor by animateColorAsState(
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
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun AlbumGrid(albums: List<Album>, bottomPadding: Dp, onOpen: (Album) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        items(albums, key = { it.id }) { album ->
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
private fun ArtistList(artists: List<Artist>, bottomPadding: Dp, onOpen: (Artist) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(top = 4.dp, bottom = bottomPadding)) {
        items(artists, key = { it.name }) { artist ->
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
