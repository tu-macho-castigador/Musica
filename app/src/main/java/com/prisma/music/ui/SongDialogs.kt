package com.prisma.music.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.prisma.music.PlayerViewModel
import com.prisma.music.data.Song

/** Diálogo para elegir a qué playlist añadir una canción (o crear una nueva). */
@Composable
fun PlaylistPickerDialog(
    song: Song,
    vm: PlayerViewModel,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }
    val playlists = vm.userDataRepo.playlists

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Añadir a playlist") },
        text = {
            Column {
                if (playlists.isNotEmpty()) {
                    Text(
                        text = "Elige una:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    playlists.forEach { playlist ->
                        TextButton(onClick = {
                            vm.userDataRepo.addToPlaylist(playlist.id, song.id)
                            onDismiss()
                        }) {
                            Text(playlist.name)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nueva playlist") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (newName.isNotBlank()) {
                        val pl = vm.userDataRepo.createPlaylist(newName.trim())
                        vm.userDataRepo.addToPlaylist(pl.id, song.id)
                        onDismiss()
                    }
                }
            ) {
                Text("Crear y añadir")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

/** Diálogo con datos de una canción (artista, álbum, duración, carpeta). */
@Composable
fun SongInfoDialog(song: Song, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(song.title) },
        text = {
            Column {
                InfoRow("Artista", song.artist)
                InfoRow("Álbum", song.album)
                InfoRow("Duración", formatTime(song.durationMs))
                InfoRow("Carpeta", song.folder.ifEmpty { "Raíz" })
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.padding(vertical = 4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(80.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}