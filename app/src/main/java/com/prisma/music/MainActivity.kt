package com.prisma.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.prisma.music.ui.PrismaApp
import com.prisma.music.ui.theme.PrismaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: PlayerViewModel by viewModels()

    @Volatile
    private var splashTimedOut: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        lifecycleScope.launch {
            delay(1000)
            splashTimedOut = true
        }

        splashScreen.setKeepOnScreenCondition {
            !viewModel.cacheLoaded && !splashTimedOut
        }

        enableEdgeToEdge()
        setContent {
            val s = viewModel.settingsRepo
            PrismaTheme(
                accent = viewModel.accent,
                accentDark = viewModel.accentDark,
                themeMode = s.theme,
                accentMode = s.accentMode,
                fixedAccentColor = s.fixedAccentColor,
                glassIntensity = s.glassIntensity,
                reduceAnimations = s.reduceAnimations,
                fontId = s.fontId,
                glassTintMode = s.glassTintMode,
                glassTintColor = s.glassTintColor,
                glassStyle = s.glassStyle,
                glassBorderGlow = s.glassBorderGlow,
                performanceMode = s.performanceMode
            ) {
                PrismaApp(viewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.saveSession()
    }
}