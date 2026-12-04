package com.gigabyte.bookstore.learning.presentation.translator

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gigabyte.bookstore.data.ads.AdConfig
import com.gigabyte.bookstore.data.ads.SmartInterstitialAdManager
import com.gigabyte.bookstore.presentation.components.FacebookBannerAd
import com.gigabyte.bookstore.learning.domain.translator.BanglaPronunciationEngine
import com.gigabyte.bookstore.learning.domain.translator.SpeechCaptureState
import com.gigabyte.bookstore.learning.domain.translator.TranslationResult
import com.gigabyte.bookstore.learning.domain.translator.TranslatorDirection
import com.gigabyte.bookstore.learning.domain.translator.TranslatorLanguage
import com.gigabyte.bookstore.learning.presentation.lesson.quranTextStyle
import com.gigabyte.bookstore.learning.presentation.lesson.urduTextStyle
import com.gigabyte.bookstore.presentation.components.AppBackground
import com.gigabyte.bookstore.presentation.components.ThemedTopAppBar
import com.gigabyte.bookstore.ui.theme.adaptiveAccent

private val BANGLA_SAMPLE_PHRASES = listOf(
    "আপনি কেমন আছেন?",
    "ভাই, এর দাম কত?",
    "একটু ঠান্ডা পানি দিন",
    "রাস্তাটা কোথায়?",
    "আমি সাহায্য চাই",
    "ধন্যবাদ, ভালো থাকবেন"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LiveTranslatorScreen(
    viewModel: LiveTranslatorViewModel,
    onBackClick: () -> Unit,
    onExploreCourses: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val speechState by viewModel.speechState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val accent = Color(uiState.selectedLanguage.accentHex).adaptiveAccent()
    val activity = context as? Activity
    val sessionStartTimeMs = remember { System.currentTimeMillis() }
    var hasShownSessionInterstitial by remember { mutableStateOf(false) }

    // Preload Smart Interstitial Ad only when ads are enabled for this user
    LaunchedEffect(uiState.shouldShowAds) {
        if (uiState.shouldShowAds) {
            SmartInterstitialAdManager.getInstance(context).preloadAd()
        }
    }

    // Trigger at most 1 Smart Interstitial per session after >= 5 translations AND >= 5 minutes,
    // and never while pronunciation audio is actively playing.
    LaunchedEffect(uiState.translationCount, uiState.isSpeaking, uiState.shouldShowAds) {
        val requiredTranslations = uiState.interstitialFrequency.coerceAtLeast(5)
        val minIntervalMs = 5 * 60 * 1000L
        val elapsedSessionMs = System.currentTimeMillis() - sessionStartTimeMs
        if (
            !hasShownSessionInterstitial &&
            uiState.shouldShowAds &&
            !uiState.isSpeaking &&
            uiState.translationCount >= requiredTranslations &&
            elapsedSessionMs >= minIntervalMs &&
            activity != null
        ) {
            SmartInterstitialAdManager.getInstance(context).showInterstitialIfReady(
                activity = activity,
                forceIgnoreCounter = true,
                minCooldownMs = minIntervalMs,
                onAdShown = { hasShownSessionInterstitial = true },
                onAdClosed = {}
            )
        }
    }

    // Stop microphone capture & pronunciation audio cleanly if the app goes to background
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP) {
        viewModel.stopVoiceCapture()
        viewModel.stopSpeaking()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceCapture()
        } else {
            Toast.makeText(context, "ভয়েস অনুবাদের জন্য মাইক্রোফোন অনুমতি প্রয়োজন।", Toast.LENGTH_SHORT).show()
        }
    }

    fun triggerVoiceCapture() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) viewModel.startVoiceCapture() else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    if (uiState.showUnlockDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissUnlockDialog,
            icon = {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = Color(0xFFDC2626),
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "ফ্রি ট্রায়ালের মেয়াদ শেষ হয়েছে",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = "আপনার ৩ দিনের ফ্রি ট্রায়ালের মেয়াদ সম্পন্ন হয়েছে। সব ভাষার আনলিমিটেড লাইভ স্পোকেন, এআই অনুবাদ ও সঠিক উচ্চারণ আজীবনের জন্য অ্যাড-ফ্রি ব্যবহার করতে যেকোনো একটি কোর্স আনলক করুন।",
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissUnlockDialog()
                        onExploreCourses()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                ) {
                    Text("কোর্সগুলো দেখুন", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissUnlockDialog) {
                    Text("বন্ধ করুন")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            ThemedTopAppBar(
                title = {
                    Column {
                        Text("লাইভ ভয়েস অনুবাদক", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                        Text(
                            "বাংলা স্পিচ-টু-টেক্সট থেকে বহুভাষিক অনুবাদ",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::toggleAutoSpeak) {
                        Icon(
                            imageVector = if (uiState.autoSpeak) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (uiState.autoSpeak) "অটো অডিও চালু" else "অটো অডিও বন্ধ",
                            tint = Color.White
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (uiState.shouldShowAds) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FacebookBannerAd(
                        placementId = AdConfig.getBannerAdUnitId(),
                        adSize = com.google.android.gms.ads.AdSize.BANNER,
                        showContainer = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(vertical = 4.dp)
                    )
                }
            }
        }
    ) { padding ->
        AppBackground(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 0. Dynamic Status & Access Control Banner
                if (!uiState.isLiveSpokenUnlocked) {
                    item {
                        if (uiState.isTrialActive) {
                            // Active Free Trial Countdown Card
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.5.dp, Color(0xFF10B981)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color(0xFFD1FAE5).copy(alpha = 0.45f),
                                                    Color(0xFF10B981).copy(alpha = 0.08f)
                                                )
                                            )
                                        )
                                        .padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0xFF10B981),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.CardGiftcard,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = "🎁 ৩ দিনের ফ্রি ট্রায়াল সক্রিয় আছে!",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            )
                                            val timeText = if (uiState.trialRemainingDays > 0) {
                                                "বাকি আছে: ${uiState.trialRemainingDays} দিন ${uiState.trialRemainingHours} ঘণ্টা"
                                            } else {
                                                "বাকি আছে: ${uiState.trialRemainingHours} ঘণ্টা"
                                            }
                                            Text(
                                                text = timeText,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "সব ভাষার লাইভ ভয়েস অনুবাদ ও সঠিক উচ্চারণ ফ্রিতে উপভোগ করুন। আজীবন অ্যাড-ফ্রি ব্যবহারের জন্য যেকোনো একটি কোর্স সংগ্রহ করুন।",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.sp,
                                            textAlign = TextAlign.Center
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedButton(
                                        onClick = onExploreCourses,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0xFF059669))
                                    ) {
                                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = Color(0xFF059669), modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("কোর্সগুলো দেখুন (লাইফটাইম আনলক)", fontWeight = FontWeight.Bold, color = Color(0xFF059669), fontSize = 11.5.sp)
                                    }
                                }
                            }
                        } else {
                            // Expired Trial / Locked Card
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.5.dp, Color(0xFFEF4444)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color(0xFFFEE2E2).copy(alpha = 0.5f),
                                                    Color(0xFFEF4444).copy(alpha = 0.08f)
                                                )
                                            )
                                        )
                                        .padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0xFFEF4444),
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Lock,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "🔒 ফ্রি ট্রায়ালের মেয়াদ শেষ হয়েছে",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFB91C1C)
                                            )
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "আপনার ৩ দিনের ফ্রি ট্রায়ালের মেয়াদ সম্পন্ন হয়েছে। সব ভাষার আনলিমিটেড লাইভ স্পোকেন ও উচ্চারণ আজীবনের জন্য পেতে যেকোনো একটি কোর্স কিনুন।",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            textAlign = TextAlign.Center
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Button(
                                        onClick = onExploreCourses,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                                    ) {
                                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("কোর্সগুলো দেখুন ও আজীবন আনলক করুন", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // 1. Target Language Picker
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TranslatorLanguage.entries) { lang ->
                            val selected = lang == uiState.selectedLanguage
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectLanguage(lang) },
                                label = { Text("${lang.flag} ${lang.titleBn}", fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(lang.accentHex),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                // 2. Translation Direction Switcher
                item {
                    val fromLabel = if (uiState.direction == TranslatorDirection.BN_TO_TARGET) {
                        "🇧🇩 বাংলা (বলুন বা লিখুন)"
                    } else {
                        "${uiState.selectedLanguage.flag} ${uiState.selectedLanguage.titleBn}"
                    }
                    val toLabel = if (uiState.direction == TranslatorDirection.BN_TO_TARGET) {
                        "${uiState.selectedLanguage.flag} ${uiState.selectedLanguage.titleBn}"
                    } else {
                        "🇧🇩 প্রমিত বাংলা"
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = accent.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(fromLabel, fontWeight = FontWeight.Bold, color = accent, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            IconButton(onClick = viewModel::toggleDirection) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = "ভাষা অদলবদল করুন", tint = accent)
                            }
                            Text(
                                toLabel,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 3. Live Speech-to-Text Input Card
                item {
                    val isListening = speechState is SpeechCaptureState.Listening
                    val liveListening = speechState as? SpeechCaptureState.Listening
                    val displayedInput = if (isListening && !liveListening?.partialText.isNullOrBlank()) {
                        liveListening?.partialText.orEmpty()
                    } else {
                        uiState.inputText
                    }

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            width = 1.2.dp,
                            color = if (isListening) Color(0xFFC62828).copy(alpha = 0.6f) else accent.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isListening) "🎙️ শুনছি... কথা বলুন" else "✍️ বাংলায় বলুন বা লিখুন",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isListening) Color(0xFFC62828) else accent
                                )
                                Surface(
                                    color = accent.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (uiState.direction == TranslatorDirection.BN_TO_TARGET) {
                                            "বাংলা ➔ ${uiState.selectedLanguage.titleBn}"
                                        } else {
                                            "${uiState.selectedLanguage.titleBn} ➔ বাংলা"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = displayedInput,
                                onValueChange = viewModel::updateInputText,
                                shape = RoundedCornerShape(14.dp),
                                label = {
                                    Text(
                                        if (uiState.direction == TranslatorDirection.BN_TO_TARGET) {
                                            "বাংলায় বলুন অথবা লিখুন..."
                                        } else {
                                            "${uiState.selectedLanguage.titleBn} ভাষায় বলুন বা লিখুন..."
                                        }
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                maxLines = 4,
                                trailingIcon = {
                                    if (displayedInput.isNotEmpty() && !isListening) {
                                        IconButton(onClick = { viewModel.updateInputText("") }) {
                                            Icon(Icons.Default.Clear, contentDescription = "মুছুন")
                                        }
                                    }
                                }
                            )

                            // Live Voice Mic & Animated Waveform Row
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isListening) Color(0xFFC62828).copy(alpha = 0.08f) else accent.copy(alpha = 0.06f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    val pulse = rememberInfiniteTransition(label = "micPulse")
                                    val animScale by pulse.animateFloat(
                                        initialValue = 1.0f,
                                        targetValue = if (isListening) 1.12f else 1.0f,
                                        animationSpec = infiniteRepeatable(
                                            tween(650, easing = FastOutSlowInEasing),
                                            RepeatMode.Reverse
                                        ),
                                        label = "micScale"
                                    )

                                    FloatingActionButton(
                                        onClick = { if (isListening) viewModel.stopVoiceCapture() else triggerVoiceCapture() },
                                        containerColor = if (isListening) Color(0xFFC62828) else accent,
                                        contentColor = Color.White,
                                        modifier = Modifier.size(54.dp).scale(if (isListening) animScale else 1.0f),
                                        shape = CircleShape
                                    ) {
                                        Icon(
                                            imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                                            contentDescription = if (isListening) "শোনা থামান" else "কথা বলে লিখুন"
                                        )
                                    }

                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (isListening) {
                                            val rms = liveListening?.rmsNormalized ?: 0.3f
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = Color(0xFFC62828), modifier = Modifier.size(18.dp))
                                                Text("পরিষ্কারভাবে বলুন...", fontWeight = FontWeight.Bold, color = Color(0xFFC62828), fontSize = 13.sp)
                                            }
                                            LiveVoiceWaveBar(rmsNormalized = rms, color = Color(0xFFC62828))
                                        } else {
                                            Text(
                                                if (uiState.direction == TranslatorDirection.BN_TO_TARGET) {
                                                    "মাইক চাপুন ও বাংলায় বলুন"
                                                } else {
                                                    "মাইক চাপুন (${uiState.selectedLanguage.titleBn} ভয়েস)"
                                                },
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            )
                                            Text(
                                                "অনুবাদ + বাংলা উচ্চারণ + অডিও",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = viewModel::translateNow,
                                        enabled = !uiState.isTranslating && !isListening && uiState.inputText.isNotBlank(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                                    ) {
                                        if (uiState.isTranslating) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("অনুবাদ", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            val speechErr = (speechState as? SpeechCaptureState.Error)?.messageBn
                            val errText = speechErr ?: uiState.errorMessage
                            AnimatedVisibility(visible = !errText.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = errText.orEmpty(),
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Quick Sample Prompts when translating BN -> Target
                if (uiState.direction == TranslatorDirection.BN_TO_TARGET) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(BANGLA_SAMPLE_PHRASES) { phrase ->
                                AssistChip(
                                    onClick = { viewModel.translateSample(phrase) },
                                    label = { Text(phrase, fontSize = 12.sp) }
                                )
                            }
                        }
                    }
                }

                // 5. Rich Translation Output Card
                uiState.result?.let { result ->
                    item {
                        TranslationOutputCard(
                            result = result,
                            language = TranslatorLanguage.fromKey(result.languageKey),
                            onPlayNormal = { viewModel.speakResult(slow = false) },
                            onPlaySlow = { viewModel.speakResult(slow = true) },
                            onSpeakWord = { viewModel.speakWord(it) },
                            onCopy = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("translation", result.targetText))
                                Toast.makeText(context, "অনুবাদ কপি করা হয়েছে", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }

                // 6. Recent History
                if (uiState.history.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("সাম্প্রতিক অনুবাদ", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = viewModel::clearHistory) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("মুছুন", fontSize = 12.sp)
                            }
                        }
                    }
                    items(uiState.history.take(15)) { past ->
                        val pastLang = TranslatorLanguage.fromKey(past.languageKey)
                        val pastAccent = Color(pastLang.accentHex)
                        val pastPron = past.banglaPronunciation?.takeIf { it.isNotBlank() }
                            ?: BanglaPronunciationEngine.generate(
                                targetText = if (past.direction == TranslatorDirection.BN_TO_TARGET) past.targetText else past.sourceText,
                                language = pastLang,
                                romanizationHint = past.romanization,
                                useVocabLookup = false
                            )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, pastAccent.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth().clickable { viewModel.selectHistoryItem(past) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = pastAccent.copy(alpha = 0.12f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(pastLang.flag, fontSize = 16.sp)
                                    }
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(past.sourceText, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(past.targetText, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    pastPron?.let {
                                        Text("🗣️ উচ্চারণ: $it", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = pastAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "শুনুন", tint = pastAccent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveVoiceWaveBar(rmsNormalized: Float, color: Color) {
    val heights = listOf(0.4f, 0.75f, 1.0f, 0.65f, 0.9f, 0.5f, 0.8f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.height(20.dp)
    ) {
        heights.forEach { factor ->
            val animHeight by animateFloatAsState(
                targetValue = (6f + 14f * (rmsNormalized * factor).coerceIn(0.1f, 1.0f)),
                animationSpec = tween(120),
                label = "wave"
            )
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(animHeight.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TranslationOutputCard(
    result: TranslationResult,
    language: TranslatorLanguage,
    onPlayNormal: () -> Unit,
    onPlaySlow: () -> Unit,
    onSpeakWord: (String) -> Unit,
    onCopy: () -> Unit
) {
    val accent = Color(language.accentHex)
    val isRtlTarget = result.direction == TranslatorDirection.BN_TO_TARGET && language.isRtl
    val displayBanglaPron = result.banglaPronunciation?.takeIf { it.isNotBlank() }
        ?: BanglaPronunciationEngine.generate(
            targetText = if (result.direction == TranslatorDirection.BN_TO_TARGET) result.targetText else result.sourceText,
            language = language,
            romanizationHint = result.romanization
        )

    Card(
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Tinted Header Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.16f),
                                accent.copy(alpha = 0.05f)
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(shape = RoundedCornerShape(8.dp), color = accent) {
                            Text(
                                "${language.flag} ${language.titleBn}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)) {
                            Text(
                                result.sourceTier.badgeBn,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    IconButton(onClick = onCopy, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = "কপি করুন",
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Target translated text with native script styling
                if (isRtlTarget && language == TranslatorLanguage.URDU) {
                    Text(result.targetText, style = urduTextStyle(26.sp, bold = true))
                } else if (isRtlTarget && language == TranslatorLanguage.ARABIC) {
                    Text(result.targetText, style = quranTextStyle(26.sp, bold = true))
                } else {
                    Text(
                        result.targetText,
                        fontSize = 23.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Highlighted Bangla Pronunciation Bridge Box (Always visible when available!)
                if (!displayBanglaPron.isNullOrBlank() || !result.romanization.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = accent.copy(alpha = 0.09f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (result.direction == TranslatorDirection.TARGET_TO_BN) {
                                        "🗣️ মূল বাক্যের বাংলা উচ্চারণ"
                                    } else {
                                        "🗣️ বাংলা উচ্চারণ"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = accent.copy(alpha = 0.14f),
                                    modifier = Modifier.clickable(onClick = onPlaySlow)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "উচ্চারণ শুনুন",
                                            tint = accent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("ধীরে শুনুন", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent)
                                    }
                                }
                            }
                            displayBanglaPron?.let { pron ->
                                Text(
                                    text = pron,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 17.sp,
                                    lineHeight = 24.sp
                                )
                            }
                            // Japanese Special Kana (Hiragana) Reading Box for Kanji!
                            if (language == TranslatorLanguage.JAPANESE) {
                                val kanaText = result.kanaReading?.takeIf { it.isNotBlank() }
                                    ?: result.romanization?.let { BanglaPronunciationEngine.romajiToHiragana(it).takeIf { k -> k.isNotBlank() } }
                                if (!kanaText.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = accent.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                                            Text(
                                                text = "🔤 হিরাগানা (কানা পাঠ - কাঞ্জির উচ্চারণ):",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = accent
                                            )
                                            Text(
                                                text = kanaText,
                                                fontSize = 16.sp,
                                                lineHeight = 22.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                            result.romanization?.let { rom ->
                                Text(
                                    text = if (language == TranslatorLanguage.JAPANESE) "রোমাজি (Romaji): $rom" else "পঠন সহায়িকা: $rom",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Audio Buttons
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onPlayNormal,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("শুনুন", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onPlaySlow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.SlowMotionVideo, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ধীরে শুনুন", color = accent, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Tap-to-hear Word Breakdown with Bangla Pronunciation & Meaning
                if (result.wordBreakdown.isNotEmpty() && result.direction == TranslatorDirection.BN_TO_TARGET) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "শব্দে ট্যাপ করে আলাদা উচ্চারণ ও অর্থ দেখুন/শুনুন:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            result.wordBreakdown.forEach { tok ->
                                val wordPron = tok.bnPron?.takeIf { it.isNotBlank() }
                                    ?: BanglaPronunciationEngine.generateWord(tok.text, language)
                                val labelText = buildString {
                                    append(tok.text)
                                    if (!wordPron.isNullOrBlank() && wordPron != tok.text) {
                                        append(" (").append(wordPron).append(")")
                                    }
                                    if (!tok.bn.isNullOrBlank()) {
                                        append(" · ").append(tok.bn)
                                    }
                                }
                                AssistChip(
                                    onClick = { onSpeakWord(tok.text) },
                                    label = {
                                        Text(
                                            text = labelText,
                                            fontSize = 12.sp
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                // Grammar / Politeness Tip
                result.grammarTipBn?.let { tip ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "💡 $tip",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

