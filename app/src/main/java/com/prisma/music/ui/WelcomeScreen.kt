package com.prisma.music.ui

import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.prisma.music.ui.theme.LocalAccent

/**
 * Bienvenida de 3 pasos que se muestra la primera vez que se abre la app.
 * El último paso pide el permiso de lectura de música y luego llama a [onFinish].
 */
@Composable
fun WelcomeScreen(
    onFinish: () -> Unit,
    onRequestPermission: () -> Unit
) {
    var page by remember { mutableIntStateOf(0) }

    Box(Modifier.fillMaxSize()) {
        AppBackground(Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedContent(
                targetState = page,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(200)) },
                label = "welcomePage"
            ) { p ->
                when (p) {
                    0 -> WelcomePage(
                        title = "Tu música, sin internet",
                        body = "Prisma reproduce las canciones guardadas en tu teléfono. " +
                            "Sin cuentas, sin nube, sin anuncios. Nada sale de tu celular."
                    )
                    1 -> WelcomePage(
                        title = "Elige tus carpetas",
                        body = "Después podrás elegir de qué carpetas ver música. " +
                            "Las de WhatsApp y grabaciones empiezan desactivadas."
                    )
                    else -> WelcomePage(
                        title = "Dar permiso",
                        body = "Necesitamos permiso para leer tus canciones. " +
                            "Solo lectura, nada se sube."
                    )
                }
            }

            // Pie: indicador + botón
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Puntitos de página
                androidx.compose.foundation.layout.Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(bottom = 20.dp)
                ) {
                    repeat(3) { i ->
                        Box(
                            Modifier
                                .size(if (i == page) 10.dp else 8.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(
                                    if (i == page) LocalAccent.current
                                    else Color.White.copy(alpha = 0.3f)
                                )
                        )
                    }
                }

                if (page < 2) {
                    GlassPillButton(
                        text = "Siguiente",
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        onClick = { page += 1 },
                        filled = true
                    )
                } else {
                    GlassPillButton(
                        text = "Dar permiso",
                        icon = Icons.Rounded.MusicNote,
                        onClick = {
                            onRequestPermission()
                            onFinish()
                        },
                        filled = true
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onFinish) {
                        Text("Ahora no", color = Color.White.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomePage(title: String, body: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = LocalAccent.current,
            modifier = Modifier.size(80.dp)
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.75f),
            textAlign = TextAlign.Center
        )
    }
}