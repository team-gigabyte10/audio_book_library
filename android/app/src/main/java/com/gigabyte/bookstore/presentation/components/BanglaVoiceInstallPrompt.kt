package com.gigabyte.bookstore.presentation.components

import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gigabyte.bookstore.BanglaAudiobookApp
import com.gigabyte.bookstore.domain.tts.TTSVoiceStatus
import com.gigabyte.bookstore.domain.tts.TtsAudioHelper

/**
 * Asks the user to install Google Speech Services / Bangla TTS voice every time the app opens while
 * no usable Bangla voice is installed.
 * "Opens" = a new app process (cold start): rotation and returning from the background don't ask again.
 */
@Composable
fun BanglaVoiceInstallPrompt() {
    val context = LocalContext.current
    val app = context.applicationContext as BanglaAudiobookApp
    val voiceStatus by app.ttsManager.voiceStatus.collectAsStateWithLifecycle()
    var visible by rememberSaveable { mutableStateOf(false) }
    var waitingForInstall by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(voiceStatus) {
        if ((voiceStatus is TTSVoiceStatus.Unavailable || voiceStatus is TTSVoiceStatus.Error) &&
            !app.banglaVoicePromptHandled
        ) {
            app.banglaVoicePromptHandled = true
            visible = true
        }
    }

    // Back from the install/settings screen: re-check so speech turns on without restarting the app.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, waitingForInstall) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && waitingForInstall) {
                waitingForInstall = false
                app.ttsManager.initializeTTS(preferGoogle = true)
                app.refreshLessonBanglaVoice()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (visible) {
        val hasGoogleTts = remember(visible) { TtsAudioHelper.isGoogleTtsInstalled(context) }

        AlertDialog(
            onDismissRequest = { visible = false },
            title = {
                Text(
                    if (hasGoogleTts) "বাংলা ভয়েস ডাটা ডাউনলোড করুন"
                    else "Google ভয়েস সার্ভিস ইনস্টল করুন"
                )
            },
            text = {
                Text(
                    if (hasGoogleTts) {
                        "আপনার ফোনে বাংলা Text-to-Speech ভয়েস ডাটা ইনস্টল করা নেই। " +
                            "অডিওবুক ও কোর্সের স্পষ্ট উচ্চারণ শুনতে Google Speech Services থেকে বাংলা (Bangladesh/India) ভয়েস ডাউনলোড করুন।"
                    } else {
                        "আপনার ফোনের ডিফল্ট ভয়েস ইঞ্জিনে বাংলা সাপোর্ট নেই (Samsung/OEM ফোনে এটি সাধারণত হয়ে থাকে)। " +
                            "স্পষ্ট বাংলা ও বিদেশি ভাষার অডিও শুনতে Play Store থেকে বিনামূল্যে \"Speech Recognition & Synthesis from Google\" ইনস্টল করুন।"
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    visible = false
                    waitingForInstall = true
                    if (!hasGoogleTts) {
                        if (!TtsAudioHelper.openGoogleTtsInPlayStore(context)) {
                            app.ttsManager.openTtsSettings()
                        }
                    } else {
                        // Target Google TTS data installer directly so Samsung devices don't open Samsung TTS installer
                        val openedGoogleInstaller = runCatching {
                            context.startActivity(
                                Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
                                    .setPackage(TtsAudioHelper.GOOGLE_TTS_PACKAGE)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }.isSuccess
                        if (!openedGoogleInstaller) {
                            val openedGeneric = runCatching {
                                context.startActivity(
                                    Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }.isSuccess
                            if (!openedGeneric) {
                                app.ttsManager.openTtsSettings()
                            }
                        }
                    }
                }) {
                    Text(if (hasGoogleTts) "ভয়েস ডাউনলোড করুন" else "Play Store-এ যান")
                }
            },
            dismissButton = {
                TextButton(onClick = { visible = false }) { Text("এখন না") }
            }
        )
    }
}
