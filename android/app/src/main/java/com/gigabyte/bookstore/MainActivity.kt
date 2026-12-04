package com.gigabyte.bookstore

import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gigabyte.bookstore.presentation.components.BanglaVoiceInstallPrompt
import com.gigabyte.bookstore.presentation.components.ForceUpdateDialog
import com.gigabyte.bookstore.presentation.navigation.AppNavHost
import com.gigabyte.bookstore.ui.theme.BanglaAudiobookTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_MUSIC
        val app = application as BanglaAudiobookApp
        setContent {
            val themeMode by app.preferences.themeMode.collectAsStateWithLifecycle()
            val pricingConfig by app.preferences.pricingConfig.collectAsStateWithLifecycle()
            val systemInDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                "light" -> false
                "dark" -> true
                else -> systemInDark
            }

            // Modern, official Android 15+ edge-to-edge system bar configuration
            // Status bar sits over dark teal/dark scrim in both Light & Dark modes -> always white icons
            // Navigation bar adapts to Light/Dark screen surface via SystemBarStyle.auto
            DisposableEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { isDarkTheme }
                )
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
                    .isAppearanceLightStatusBars = false
                onDispose {}
            }

            val currentVersionCode = BuildConfig.VERSION_CODE
            val isMandatoryUpdate = remember(pricingConfig, currentVersionCode) {
                (currentVersionCode < pricingConfig.minRequiredVersionCode) ||
                (pricingConfig.isForceUpdateRequired && currentVersionCode < pricingConfig.latestVersionCode)
            }

            BanglaAudiobookTheme(darkTheme = isDarkTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavHost()
                    BanglaVoiceInstallPrompt()
                    if (isMandatoryUpdate) {
                        ForceUpdateDialog(config = pricingConfig)
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            val app = application as? BanglaAudiobookApp
            val isAudiobookPlaying = app?.player?.playbackState?.value?.isPlaying == true
            // Keep active audiobook playback & ForegroundService running smoothly when phone locks or minimizes
            if (!isAudiobookPlaying) {
                app?.ttsManager?.stop()
            }
            app?.stopLessonAudioIfInitialized()
        }
    }

    override fun onDestroy() {
        if (isFinishing && !isChangingConfigurations) {
            val app = application as? BanglaAudiobookApp
            val isAudiobookPlaying = app?.player?.playbackState?.value?.isPlaying == true
            if (!isAudiobookPlaying) {
                app?.player?.stopAndClose()
                app?.ttsManager?.stop()
            }
            app?.stopLessonAudioIfInitialized()
        }
        super.onDestroy()
    }
}
