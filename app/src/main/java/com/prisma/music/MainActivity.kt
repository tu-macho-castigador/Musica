package com.prisma.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.prisma.music.ui.PrismaApp
import com.prisma.music.ui.theme.PrismaTheme

class MainActivity : ComponentActivity() {

    private val viewModel: PlayerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PrismaTheme(accent = viewModel.accent, accentDark = viewModel.accentDark) {
                PrismaApp(viewModel)
            }
        }
    }
}
