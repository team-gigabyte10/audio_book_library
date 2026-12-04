package com.gigabyte.bookstore.presentation.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gigabyte.bookstore.BanglaAudiobookApp
import com.gigabyte.bookstore.data.preferences.AppPreferences
import com.gigabyte.bookstore.data.repository.HomeRepository
import com.gigabyte.bookstore.data.repository.OfflineStorageStats
import com.gigabyte.bookstore.domain.tts.BanglaTTSManager
import com.gigabyte.bookstore.domain.tts.BanglaVoiceProfile
import com.gigabyte.bookstore.domain.tts.TTSVoiceStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as BanglaAudiobookApp
    private val preferences: AppPreferences = app.preferences
    private val syncManager = app.syncManager
    private val homeRepository = app.homeRepository
    val ttsManager: BanglaTTSManager = app.ttsManager

    private val _offlineStorageStats = MutableStateFlow(OfflineStorageStats())
    val offlineStorageStats: StateFlow<OfflineStorageStats> = _offlineStorageStats.asStateFlow()

    private val _isSyncingCatalog = MutableStateFlow(false)
    val isSyncingCatalog: StateFlow<Boolean> = _isSyncingCatalog.asStateFlow()

    private val _storageStatusMessage = MutableStateFlow<String?>(null)
    val storageStatusMessage: StateFlow<String?> = _storageStatusMessage.asStateFlow()

    init {
        refreshStorageStats()
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            _offlineStorageStats.value = syncManager.getOfflineStorageStats()
        }
    }

    fun forceSyncCatalog() {
        if (_isSyncingCatalog.value) return
        viewModelScope.launch {
            _isSyncingCatalog.value = true
            _storageStatusMessage.value = null
            try {
                val syncedBooks = syncManager.syncBooksForUser(preferences.userStatus.value, forceRefresh = true)
                val bundles = homeRepository.getAudioBundles()
                if (bundles.isNotEmpty()) syncManager.homeCatalogCache.saveBundles(bundles)
                val banners = homeRepository.getBanners()
                if (banners.isNotEmpty()) syncManager.homeCatalogCache.saveBanners(banners)
                preferences.setLastHomeCatalogSyncTime()
                _offlineStorageStats.value = syncManager.getOfflineStorageStats()
                _storageStatusMessage.value = "✓ ক্যাটালগ আপডেট সম্পন্ন (${syncedBooks.size} টি বই লোকালে সংরক্ষিত)"
            } catch (e: Exception) {
                _storageStatusMessage.value = "সিঙ্ক করা যায়নি। ইন্টারনেট সংযোগ যাচাই করুন।"
            } finally {
                _isSyncingCatalog.value = false
            }
        }
    }

    fun clearOfflineCache() {
        viewModelScope.launch {
            _offlineStorageStats.value = syncManager.clearOfflineCache(
                clearCovers = true,
                clearMarkdown = true,
                clearImageCache = true
            )
            _storageStatusMessage.value = "✓ অফলাইন ক্যাশ পরিষ্কার করা হয়েছে।"
        }
    }

    val voiceStatus: StateFlow<TTSVoiceStatus> = ttsManager.voiceStatus
    val allVoices: StateFlow<List<BanglaVoiceProfile>> = ttsManager.allVoices
    val currentVoice: StateFlow<BanglaVoiceProfile> = ttsManager.currentVoice
    val isSamplePlaying: StateFlow<Boolean> = ttsManager.isSamplePlaying
    val speechRate: StateFlow<Float> = preferences.speechRate
    val speechPitch: StateFlow<Float> = preferences.speechPitch
    val autoPlayNext: StateFlow<Boolean> = preferences.autoPlayNext
    val keepScreenAwake: StateFlow<Boolean> = preferences.keepScreenAwake
    val fullAudiobookMode: StateFlow<Boolean> = preferences.fullAudiobookMode
    val themeMode: StateFlow<String> = preferences.themeMode
    val userEmail: StateFlow<String> = preferences.userEmail
    private val userRepository = app.userRepository

    fun deleteAccount(onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = userRepository.deleteUserAccount()
            onComplete(result.isSuccess)
        }
    }

    fun setThemeMode(mode: String) {
        preferences.setThemeMode(mode)
    }

    fun selectVoiceProfile(profile: BanglaVoiceProfile) {
        preferences.setSelectedVoiceId(profile.id)
        preferences.setSpeechPitch(profile.targetPitch)
        preferences.setSpeechRate(profile.targetSpeed)
        ttsManager.selectVoiceProfile(profile, applyPitchSpeed = true)
    }

    fun testVoiceSample(profile: BanglaVoiceProfile) {
        ttsManager.testVoiceSample(profile)
    }

    fun setSpeechRate(rate: Float) {
        preferences.setSpeechRate(rate)
        ttsManager.setSpeechRate(rate)
    }

    fun setSpeechPitch(pitch: Float) {
        preferences.setSpeechPitch(pitch)
        ttsManager.setPitch(pitch)
    }

    fun setAutoPlayNext(autoPlay: Boolean) {
        preferences.setAutoPlayNext(autoPlay)
    }

    fun setKeepScreenAwake(keepAwake: Boolean) {
        preferences.setKeepScreenAwake(keepAwake)
    }

    fun setFullAudiobookMode(isFull: Boolean) {
        preferences.setFullAudiobookMode(isFull)
    }

    fun testBanglaVoice() {
        ttsManager.testBanglaVoice()
    }

    fun openTtsSettings() {
        com.gigabyte.bookstore.data.ads.AdConfig.suppressNextAppOpenAd()
        ttsManager.openTtsSettings()
    }

    fun reloadTts() {
        ttsManager.initializeTTS()
    }
}
