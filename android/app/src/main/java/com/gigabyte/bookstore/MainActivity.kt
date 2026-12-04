package com.gigabyte.bookstore

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gigabyte.bookstore.presentation.components.BanglaVoiceInstallPrompt
import com.gigabyte.bookstore.presentation.components.ForceUpdateDialog
import com.gigabyte.bookstore.presentation.navigation.AppNavHost
import com.gigabyte.bookstore.service.AudiobookForegroundService
import com.gigabyte.bookstore.ui.theme.BanglaAudiobookTheme

class MainActivity : ComponentActivity() {
    private val openPlayerTriggerState = mutableLongStateOf(0L)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(AudiobookForegroundService.EXTRA_OPEN_PLAYER, false)) {
            openPlayerTriggerState.longValue = System.currentTimeMillis()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_MUSIC
        if (intent?.getBooleanExtra(AudiobookForegroundService.EXTRA_OPEN_PLAYER, false) == true) {
            openPlayerTriggerState.longValue = System.currentTimeMillis()
        }
        val app = application as BanglaAudiobookApp
        setContent {
            val themeMode by app.preferences.themeMode.collectAsStateWithLifecycle()
            val pricingConfig by app.preferences.pricingConfig.collectAsStateWithLifecycle()
            val playbackState by app.player.playbackState.collectAsStateWithLifecycle()
            val openPlayerTrigger by openPlayerTriggerState
            val systemInDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                "light" -> false
                "dark" -> true
                else -> systemInDark
            }

            var hasRequestedNotifPermission by remember { mutableStateOf(false) }
            val notifPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { /* User decision respected silently */ }

            // Request POST_NOTIFICATIONS on Android 13+ when audiobook playback starts so lock-screen controls appear
            LaunchedEffect(playbackState.isPlaying) {
                if (playbackState.isPlaying &&
                    !hasRequestedNotifPermission &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ) {
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        hasRequestedNotifPermission = true
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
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
                    AppNavHost(openPlayerTrigger = openPlayerTrigger)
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
