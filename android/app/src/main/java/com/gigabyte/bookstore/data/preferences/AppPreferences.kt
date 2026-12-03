package com.gigabyte.bookstore.data.preferences

import com.gigabyte.bookstore.data.models.AppPricingConfig
import com.gigabyte.bookstore.data.models.BookUnlockPolicy
import com.gigabyte.bookstore.data.models.CourseUnlockPolicy
import com.gigabyte.bookstore.data.models.LiveTranslatePolicy

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("bangla_audiobook_prefs", Context.MODE_PRIVATE)

    private val _speechRate = MutableStateFlow(prefs.getFloat(KEY_SPEECH_RATE, 1.0f))
    val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    private val _speechPitch = MutableStateFlow(prefs.getFloat(KEY_SPEECH_PITCH, 1.0f))
    val speechPitch: StateFlow<Float> = _speechPitch.asStateFlow()

    private val _autoPlayNext = MutableStateFlow(prefs.getBoolean(KEY_AUTO_PLAY_NEXT, true))
    val autoPlayNext: StateFlow<Boolean> = _autoPlayNext.asStateFlow()

    private val _keepScreenAwake = MutableStateFlow(prefs.getBoolean(KEY_KEEP_SCREEN_AWAKE, false))
    val keepScreenAwake: StateFlow<Boolean> = _keepScreenAwake.asStateFlow()

    private val _fullAudiobookMode = MutableStateFlow(prefs.getBoolean(KEY_FULL_AUDIOBOOK_MODE, true))
    val fullAudiobookMode: StateFlow<Boolean> = _fullAudiobookMode.asStateFlow()

    private val _readerFontSize = MutableStateFlow(prefs.getInt(KEY_READER_FONT_SIZE, 18))
    val readerFontSize: StateFlow<Int> = _readerFontSize.asStateFlow()

    private val _quranArabicFontSize = MutableStateFlow(prefs.getInt("quran_arabic_font_size", 28).coerceIn(22, 38))
    val quranArabicFontSize: StateFlow<Int> = _quranArabicFontSize.asStateFlow()

    fun setQuranArabicFontSize(sizeSp: Int) {
        val clamped = sizeSp.coerceIn(22, 38)
        prefs.edit().putInt("quran_arabic_font_size", clamped).apply()
        _quranArabicFontSize.value = clamped
    }

    private val _selectedVoiceId = MutableStateFlow(prefs.getString(KEY_SELECTED_VOICE_ID, "voice_natural_clear") ?: "voice_natural_clear")
    val selectedVoiceId: StateFlow<String> = _selectedVoiceId.asStateFlow()

    private val _themeMode = MutableStateFlow(prefs.getString(KEY_THEME_MODE, "system") ?: "system")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    fun setThemeMode(mode: String) {
        prefs.edit().putString(KEY_THEME_MODE, mode).apply()
        _themeMode.value = mode
    }

    fun setSpeechRate(rate: Float) {
        prefs.edit().putFloat(KEY_SPEECH_RATE, rate).apply()
        _speechRate.value = rate
    }

    fun setSpeechPitch(pitch: Float) {
        prefs.edit().putFloat(KEY_SPEECH_PITCH, pitch).apply()
        _speechPitch.value = pitch
    }

    fun setSelectedVoiceId(voiceId: String) {
        prefs.edit().putString(KEY_SELECTED_VOICE_ID, voiceId).apply()
        _selectedVoiceId.value = voiceId
    }

    fun setAutoPlayNext(autoPlay: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_PLAY_NEXT, autoPlay).apply()
        _autoPlayNext.value = autoPlay
    }

    fun setKeepScreenAwake(keepAwake: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_SCREEN_AWAKE, keepAwake).apply()
        _keepScreenAwake.value = keepAwake
    }

    fun setFullAudiobookMode(isFull: Boolean) {
        prefs.edit().putBoolean(KEY_FULL_AUDIOBOOK_MODE, isFull).apply()
        _fullAudiobookMode.value = isFull
    }

    fun setReaderFontSize(size: Int) {
        prefs.edit().putInt(KEY_READER_FONT_SIZE, size).apply()
        _readerFontSize.value = size
    }

    // English learning module settings
    private val _learnBnAudio = MutableStateFlow(prefs.getBoolean(KEY_LEARN_BN_AUDIO, true))
    val learnBnAudio: StateFlow<Boolean> = _learnBnAudio.asStateFlow()

    private val _learnWordByWord = MutableStateFlow(prefs.getBoolean(KEY_LEARN_WORD_BY_WORD, false))
    val learnWordByWord: StateFlow<Boolean> = _learnWordByWord.asStateFlow()

    private val _learnAutoAdvance = MutableStateFlow(prefs.getBoolean(KEY_LEARN_AUTO_ADVANCE, true))
    val learnAutoAdvance: StateFlow<Boolean> = _learnAutoAdvance.asStateFlow()

    private val _learnLoopLesson = MutableStateFlow(prefs.getBoolean(KEY_LEARN_LOOP_LESSON, false))
    val learnLoopLesson: StateFlow<Boolean> = _learnLoopLesson.asStateFlow()

    fun setLearnBnAudio(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LEARN_BN_AUDIO, enabled).apply()
        _learnBnAudio.value = enabled
    }

    fun setLearnWordByWord(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LEARN_WORD_BY_WORD, enabled).apply()
        _learnWordByWord.value = enabled
    }

    fun setLearnAutoAdvance(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LEARN_AUTO_ADVANCE, enabled).apply()
        _learnAutoAdvance.value = enabled
    }

    fun setLearnLoopLesson(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LEARN_LOOP_LESSON, enabled).apply()
        _learnLoopLesson.value = enabled
    }

    private val _learnRepeatCount = MutableStateFlow(prefs.getInt(KEY_LEARN_REPEAT_COUNT, 3))
    val learnRepeatCount: StateFlow<Int> = _learnRepeatCount.asStateFlow()

    private val _learnRepeatItem = MutableStateFlow(prefs.getBoolean(KEY_LEARN_REPEAT_ITEM, false))
    val learnRepeatItem: StateFlow<Boolean> = _learnRepeatItem.asStateFlow()

    fun setLearnRepeatCount(count: Int) {
        prefs.edit().putInt(KEY_LEARN_REPEAT_COUNT, count).apply()
        _learnRepeatCount.value = count
    }

    fun setLearnRepeatItem(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LEARN_REPEAT_ITEM, enabled).apply()
        _learnRepeatItem.value = enabled
    }

    /** Urdu course only (plan decision 11.5): true plays the female-speaker version of each item. */
    private val _learnUrFemaleSpeaker = MutableStateFlow(prefs.getString(KEY_LEARN_UR_SPEAKER_GENDER, "m") == "f")
    val learnUrFemaleSpeaker: StateFlow<Boolean> = _learnUrFemaleSpeaker.asStateFlow()

    fun setLearnUrFemaleSpeaker(female: Boolean) {
        prefs.edit().putString(KEY_LEARN_UR_SPEAKER_GENDER, if (female) "f" else "m").apply()
        _learnUrFemaleSpeaker.value = female
    }

    /** Hindi course only (plan decision 11.3): true plays the female-speaker version of each item. */
    private val _learnHiFemaleSpeaker = MutableStateFlow(prefs.getString(KEY_LEARN_HI_SPEAKER_GENDER, "m") == "f")
    val learnHiFemaleSpeaker: StateFlow<Boolean> = _learnHiFemaleSpeaker.asStateFlow()

    fun setLearnHiFemaleSpeaker(female: Boolean) {
        prefs.edit().putString(KEY_LEARN_HI_SPEAKER_GENDER, if (female) "f" else "m").apply()
        _learnHiFemaleSpeaker.value = female
    }

    /** Japanese course voice gender: "female", "male", or "auto". */
    private val _learnJaSpeakerGender = MutableStateFlow(prefs.getString(KEY_LEARN_JA_SPEAKER_GENDER, "female") ?: "female")
    val learnJaSpeakerGender: StateFlow<String> = _learnJaSpeakerGender.asStateFlow()

    fun setLearnJaSpeakerGender(gender: String) {
        prefs.edit().putString(KEY_LEARN_JA_SPEAKER_GENDER, gender).apply()
        _learnJaSpeakerGender.value = gender
    }

    /** Quran course male Qari reciter profile: "husary_muallim" (default) or "alafasy". */
    private val _learnQuranReciter = MutableStateFlow(prefs.getString(KEY_LEARN_QURAN_RECITER, "husary_muallim") ?: "husary_muallim")
    val learnQuranReciter: StateFlow<String> = _learnQuranReciter.asStateFlow()

    fun setLearnQuranReciter(reciterId: String) {
        prefs.edit().putString(KEY_LEARN_QURAN_RECITER, reciterId).apply()
        _learnQuranReciter.value = reciterId
    }

    private val _learnTranslatorAutoSpeak = MutableStateFlow(prefs.getBoolean(KEY_LEARN_TRANSLATOR_AUTO_SPEAK, true))
    val learnTranslatorAutoSpeak: StateFlow<Boolean> = _learnTranslatorAutoSpeak.asStateFlow()

    fun setLearnTranslatorAutoSpeak(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LEARN_TRANSLATOR_AUTO_SPEAK, enabled).apply()
        _learnTranslatorAutoSpeak.value = enabled
    }

    private val _learnTranslatorHistoryJson = MutableStateFlow(prefs.getString(KEY_LEARN_TRANSLATOR_HISTORY, "[]") ?: "[]")
    val learnTranslatorHistoryJson: StateFlow<String> = _learnTranslatorHistoryJson.asStateFlow()

    fun setLearnTranslatorHistoryJson(json: String) {
        prefs.edit().putString(KEY_LEARN_TRANSLATOR_HISTORY, json).apply()
        _learnTranslatorHistoryJson.value = json
    }

    companion object {
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_SPEECH_PITCH = "speech_pitch"
        private const val KEY_AUTO_PLAY_NEXT = "auto_play_next"
        private const val KEY_KEEP_SCREEN_AWAKE = "keep_screen_awake"
        private const val KEY_FULL_AUDIOBOOK_MODE = "full_audiobook_mode"
        private const val KEY_READER_FONT_SIZE = "reader_font_size"
        private const val KEY_SELECTED_VOICE_ID = "selected_voice_id"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LEARN_BN_AUDIO = "learn_bn_audio"
        private const val KEY_LEARN_WORD_BY_WORD = "learn_word_by_word"
        private const val KEY_LEARN_AUTO_ADVANCE = "learn_auto_advance"
        private const val KEY_LEARN_LOOP_LESSON = "learn_loop_lesson"
        private const val KEY_LEARN_REPEAT_COUNT = "learn_repeat_count"
        private const val KEY_LEARN_REPEAT_ITEM = "learn_repeat_item"
        private const val KEY_LEARN_UR_SPEAKER_GENDER = "learn_ur_speaker_gender"
        private const val KEY_LEARN_HI_SPEAKER_GENDER = "learn_hi_speaker_gender"
        private const val KEY_LEARN_JA_SPEAKER_GENDER = "learn_ja_speaker_gender"
        private const val KEY_LEARN_QURAN_RECITER = "learn_quran_reciter"
        private const val KEY_LEARN_TRANSLATOR_AUTO_SPEAK = "learn_translator_auto_speak"
        private const val KEY_LEARN_TRANSLATOR_HISTORY = "learn_translator_history"

        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_IS_GUEST_MODE = "is_guest_mode"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_INSTITUTE = "user_institute"
        private const val KEY_USER_ADDRESS = "user_address"
        private const val KEY_USER_PHONE = "user_phone"
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_USER_STATUS = "user_status"
        private const val KEY_USER_BALANCE = "user_balance"
        private const val KEY_REFERRAL_CODE = "referral_code"
        private const val KEY_REFERRED_BY = "referred_by"
        private const val KEY_CREATED_AT = "created_at"
        private const val KEY_LAST_LOGIN_AT = "last_login_at"
        private const val KEY_UNLOCKED_BUNDLES = "unlocked_bundles"
        private const val KEY_BOOKMARKED_BOOKS = "bookmarked_book_ids"
        private const val KEY_LEARNING_BONUS_COINS = "learning_bonus_coins"
        private const val KEY_IS_ADMIN = "is_admin"
        private const val KEY_COURSE_UNLOCK_MODE = "course_unlock_mode"
        private const val KEY_ALLOW_REWARD_AD_UNLOCK = "allow_reward_ad_unlock"
        private const val KEY_REWARD_UNLOCK_HOURS = "reward_unlock_hours"
        private const val KEY_BOOK_UNLOCK_MODE = "book_unlock_mode"
        private const val KEY_ALLOW_BOOK_REWARD_AD_UNLOCK = "allow_book_reward_ad_unlock"
        private const val KEY_BOOK_REWARD_UNLOCK_HOURS = "book_reward_unlock_hours"
        private const val KEY_FREE_BOOKS_PER_CATEGORY_COUNT = "free_books_per_category_count"
        private const val KEY_LIVE_TRANSLATE_ACCESS_MODE = "live_translate_access_mode"
        private const val KEY_LIVE_TRANSLATE_TRIAL_DAYS = "live_translate_trial_days"
        private const val KEY_LIVE_TRANSLATE_ALLOW_ADS = "live_translate_allow_ads"
        private const val KEY_LIVE_TRANSLATE_INTERSTITIAL_FREQ = "live_translate_interstitial_freq"
        private const val KEY_LIVE_TRANSLATE_TRIAL_START_TIME = "live_translate_trial_start_time"
        private const val KEY_PRICE_MEGA_BUNDLE = "price_mega_bundle"
        private const val KEY_PRICE_SINGLE_COURSE = "price_single_course"
        private const val KEY_PACKAGE_PRICES_MAP = "package_prices_map"
        private const val KEY_UPDATE_FEATURES_LIST = "update_features_list"
        private const val KEY_BONUS_BUNDLE_REFERRAL = "bonus_bundle_referral"
        private const val KEY_BONUS_SINGLE_REFERRAL = "bonus_single_referral"
        private const val KEY_MIN_WITHDRAWAL_AMOUNT = "min_withdrawal_amount"
        private const val KEY_REFERRAL_MESSAGE_TEMPLATE = "referral_message_template"
        private const val KEY_PLAY_STORE_APP_TITLE = "play_store_app_title"
        private const val KEY_PLAY_STORE_APP_URL = "play_store_app_url"
        private const val KEY_MIN_REQUIRED_VERSION_CODE = "min_required_version_code"
        private const val KEY_LATEST_VERSION_CODE = "latest_version_code"
        private const val KEY_LATEST_VERSION_NAME = "latest_version_name"
        private const val KEY_FORCE_UPDATE_REQUIRED = "force_update_required"
        private const val KEY_UPDATE_TITLE = "update_title"
        private const val KEY_UPDATE_MESSAGE = "update_message"
        private const val KEY_WALLET_PIN = "wallet_pin"
        fun normalizeBundleId(bundleOrCode: String): String {
            val clean = bundleOrCode.trim().lowercase()
            return when {
                clean == "mega_bundle" || clean == "mega" || clean == "all" -> "mega_bundle"
                clean == "audiobook_bundle" || clean == "audiobook" || clean == "books" -> "audiobook_bundle"
                clean.contains("quran") || clean == "qr" -> "quran_course"
                clean.contains("regional") || clean == "bd" -> "regional_course"
                clean.contains("japan") || clean == "jp" -> "japanese_course"
                clean.contains("chinese") || clean == "zh" || clean == "china" || clean == "mandarin" -> "chinese_course"
                clean.contains("german") || clean == "de" || clean == "deutsch" -> "german_course"
                clean.contains("arabic") || clean == "ar" || clean == "arab" -> "arabic_course"
                clean.contains("korean") || clean == "ko" || clean == "korea" -> "korean_course"
                clean.contains("urdu") || clean == "ur" -> "urdu_course"
                clean.contains("hindi") || clean == "hi" -> "hindi_course"
                clean.contains("english") || clean == "en" -> "english_course"
                else -> clean
            }
        }

        fun getCourseBundleId(courseType: String = "", partId: String = ""): String {
            val cleanCourse = courseType.trim().lowercase()
            val cleanPart = partId.trim().lowercase()
            return when {
                cleanCourse.startsWith("qr") || cleanCourse.contains("quran") || cleanPart.startsWith("qr") || cleanPart.contains("quran") -> "quran_course"
                cleanCourse.startsWith("bd") || cleanCourse.startsWith("regional") || cleanCourse.contains("regional") || cleanPart.startsWith("bd") || cleanPart.startsWith("regional") -> "regional_course"
                cleanCourse.startsWith("jp") || cleanCourse.startsWith("ja") || cleanCourse.contains("japan") || cleanPart.startsWith("jp") || cleanPart.startsWith("ja") -> "japanese_course"
                cleanCourse.startsWith("zh") || cleanCourse.startsWith("cn") || cleanCourse.contains("chin") || cleanCourse.contains("mandarin") || cleanPart.startsWith("zh") || cleanPart.startsWith("cn") -> "chinese_course"
                cleanCourse.startsWith("de") || cleanCourse.contains("german") || cleanCourse.contains("deutsch") || cleanPart.startsWith("de") -> "german_course"
                cleanCourse.startsWith("ar") || cleanCourse.contains("arab") || cleanPart.startsWith("ar") -> "arabic_course"
                cleanCourse.startsWith("ko") || cleanCourse.contains("korea") || cleanPart.startsWith("ko") -> "korean_course"
                cleanCourse.startsWith("ur") || cleanCourse.contains("urdu") || cleanPart.startsWith("ur") -> "urdu_course"
                cleanCourse.startsWith("hi") || cleanCourse.contains("hindi") || cleanPart.startsWith("hi") -> "hindi_course"
                cleanCourse == "audiobook" || cleanCourse == "audiobook_bundle" || cleanPart.startsWith("audiobook") -> "audiobook_bundle"
                else -> "english_course"
            }
        }
    }

    // User session flows
    private val _isLoggedIn = MutableStateFlow(prefs.getBoolean(KEY_IS_LOGGED_IN, false))
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _isGuestMode = MutableStateFlow(
        prefs.getBoolean(KEY_IS_GUEST_MODE, !prefs.getBoolean(KEY_IS_LOGGED_IN, false))
    )
    val isGuestMode: StateFlow<Boolean> = _isGuestMode.asStateFlow()

    fun setGuestMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_IS_GUEST_MODE, enabled).apply()
        _isGuestMode.value = enabled
    }

    private val _unlockedBundles = MutableStateFlow<Set<String>>(
        prefs.getStringSet(KEY_UNLOCKED_BUNDLES, emptySet()) ?: emptySet()
    )
    val unlockedBundles: StateFlow<Set<String>> = _unlockedBundles.asStateFlow()

    fun getUnlockedBundles(): Set<String> = _unlockedBundles.value

    fun setUnlockedBundles(bundles: Set<String>) {
        prefs.edit().putStringSet(KEY_UNLOCKED_BUNDLES, bundles).apply()
        _unlockedBundles.value = bundles
    }

    fun addUnlockedBundle(bundle: String) {
        val updated = _unlockedBundles.value.toMutableSet().apply { add(bundle) }
        prefs.edit().putStringSet(KEY_UNLOCKED_BUNDLES, updated).apply()
        _unlockedBundles.value = updated
    }

    fun isBundleUnlocked(bundleId: String): Boolean {
        if (_isAdmin.value) return true
        if (_unlockedBundles.value.contains("mega_bundle")) return true
        val normalized = normalizeBundleId(bundleId)
        return _unlockedBundles.value.contains(normalized)
    }

    /**
     * Live Spoken (Live Translator) is unlocked if ANY course was purchased,
     * or if user has paid status, or is admin.
     */
    fun hasAnyCoursePurchased(): Boolean {
        if (_isAdmin.value) return true
        if (_userStatus.value.equals("paid", ignoreCase = true) || _userStatus.value.equals("active", ignoreCase = true)) return true
        return _unlockedBundles.value.isNotEmpty()
    }

    fun isLiveSpokenUnlocked(): Boolean = hasAnyCoursePurchased()

    // -------------------------------------------------------------
    // Bookmarks (Saved Books)
    // -------------------------------------------------------------
    private val _bookmarkedBookIds = MutableStateFlow<Set<String>>(
        prefs.getStringSet(KEY_BOOKMARKED_BOOKS, emptySet()) ?: emptySet()
    )
    val bookmarkedBookIds: StateFlow<Set<String>> = _bookmarkedBookIds.asStateFlow()

    fun isBookmarked(bookId: String): Boolean = _bookmarkedBookIds.value.contains(bookId)

    fun addBookmark(bookId: String) {
        val updated = _bookmarkedBookIds.value.toMutableSet().apply { add(bookId) }
        prefs.edit().putStringSet(KEY_BOOKMARKED_BOOKS, updated).apply()
        _bookmarkedBookIds.value = updated
    }

    fun removeBookmark(bookId: String) {
        val updated = _bookmarkedBookIds.value.toMutableSet().apply { remove(bookId) }
        prefs.edit().putStringSet(KEY_BOOKMARKED_BOOKS, updated).apply()
        _bookmarkedBookIds.value = updated
    }

    fun toggleBookmark(bookId: String): Boolean {
        return if (isBookmarked(bookId)) {
            removeBookmark(bookId)
            false
        } else {
            addBookmark(bookId)
            true
        }
    }

    // -------------------------------------------------------------
    // Learning Bonus Coins (Earned via optional voluntary reward ads)
    // -------------------------------------------------------------
    private val _learningBonusCoins = MutableStateFlow(
        prefs.getInt(KEY_LEARNING_BONUS_COINS, 0)
    )
    val learningBonusCoins: StateFlow<Int> = _learningBonusCoins.asStateFlow()

    fun addLearningBonusCoins(amount: Int): Int {
        if (amount <= 0) return _learningBonusCoins.value
        val updated = _learningBonusCoins.value + amount
        prefs.edit().putInt(KEY_LEARNING_BONUS_COINS, updated).apply()
        _learningBonusCoins.value = updated
        return updated
    }

    // -------------------------------------------------------------
    // Course Unlock Policy (Controlled via Firebase Firestore)
    // -------------------------------------------------------------
    private val _courseUnlockMode = MutableStateFlow(
        prefs.getString(KEY_COURSE_UNLOCK_MODE, CourseUnlockPolicy.MODE_AD_AND_PAID) ?: CourseUnlockPolicy.MODE_AD_AND_PAID
    )
    val courseUnlockMode: StateFlow<String> = _courseUnlockMode.asStateFlow()

    private val _allowRewardAdUnlock = MutableStateFlow(
        prefs.getBoolean(KEY_ALLOW_REWARD_AD_UNLOCK, true)
    )
    val allowRewardAdUnlock: StateFlow<Boolean> = _allowRewardAdUnlock.asStateFlow()

    private val _rewardUnlockHours = MutableStateFlow(
        prefs.getInt(KEY_REWARD_UNLOCK_HOURS, 24)
    )
    val rewardUnlockHours: StateFlow<Int> = _rewardUnlockHours.asStateFlow()

    fun isRewardAdUnlockAllowed(): Boolean {
        return _allowRewardAdUnlock.value && !_courseUnlockMode.value.equals(CourseUnlockPolicy.MODE_PAID_ONLY, ignoreCase = true)
    }

    fun getCourseUnlockPolicy(): CourseUnlockPolicy {
        return CourseUnlockPolicy(
            unlockMode = _courseUnlockMode.value,
            allowRewardedAdUnlock = _allowRewardAdUnlock.value,
            rewardUnlockHours = _rewardUnlockHours.value
        )
    }

    fun saveCourseUnlockPolicy(policy: CourseUnlockPolicy) {
        prefs.edit()
            .putString(KEY_COURSE_UNLOCK_MODE, policy.unlockMode)
            .putBoolean(KEY_ALLOW_REWARD_AD_UNLOCK, policy.allowRewardedAdUnlock)
            .putInt(KEY_REWARD_UNLOCK_HOURS, policy.rewardUnlockHours)
            .apply()
        _courseUnlockMode.value = policy.unlockMode
        _allowRewardAdUnlock.value = policy.allowRewardedAdUnlock
        _rewardUnlockHours.value = policy.rewardUnlockHours
        _unlockedModuleUpdates.value = System.currentTimeMillis()
    }

    // -------------------------------------------------------------
    // Book Unlock Policy (Controlled via Firebase Firestore settings/book_config)
    // -------------------------------------------------------------
    private val _bookUnlockMode = MutableStateFlow(
        prefs.getString(KEY_BOOK_UNLOCK_MODE, BookUnlockPolicy.MODE_AD_AND_PAID) ?: BookUnlockPolicy.MODE_AD_AND_PAID
    )
    val bookUnlockMode: StateFlow<String> = _bookUnlockMode.asStateFlow()

    private val _allowBookRewardAdUnlock = MutableStateFlow(
        prefs.getBoolean(KEY_ALLOW_BOOK_REWARD_AD_UNLOCK, true)
    )
    val allowBookRewardAdUnlock: StateFlow<Boolean> = _allowBookRewardAdUnlock.asStateFlow()

    private val _bookRewardUnlockHours = MutableStateFlow(
        prefs.getInt(KEY_BOOK_REWARD_UNLOCK_HOURS, 24)
    )
    val bookRewardUnlockHours: StateFlow<Int> = _bookRewardUnlockHours.asStateFlow()

    private val _freeBooksPerCategoryCount = MutableStateFlow(
        prefs.getInt(KEY_FREE_BOOKS_PER_CATEGORY_COUNT, 1)
    )
    val freeBooksPerCategoryCount: StateFlow<Int> = _freeBooksPerCategoryCount.asStateFlow()

    fun isBookRewardAdUnlockAllowed(): Boolean {
        return _allowBookRewardAdUnlock.value && !_bookUnlockMode.value.equals(BookUnlockPolicy.MODE_PAID_ONLY, ignoreCase = true)
    }

    fun getFreeBooksPerCategoryCount(): Int = _freeBooksPerCategoryCount.value

    fun getBookUnlockPolicy(): BookUnlockPolicy {
        return BookUnlockPolicy(
            unlockMode = _bookUnlockMode.value,
            allowRewardedAdUnlock = _allowBookRewardAdUnlock.value,
            rewardUnlockHours = _bookRewardUnlockHours.value,
            freeBooksPerCategoryCount = _freeBooksPerCategoryCount.value
        )
    }

    fun saveBookUnlockPolicy(policy: BookUnlockPolicy) {
        prefs.edit()
            .putString(KEY_BOOK_UNLOCK_MODE, policy.unlockMode)
            .putBoolean(KEY_ALLOW_BOOK_REWARD_AD_UNLOCK, policy.allowRewardedAdUnlock)
            .putInt(KEY_BOOK_REWARD_UNLOCK_HOURS, policy.rewardUnlockHours)
            .putInt(KEY_FREE_BOOKS_PER_CATEGORY_COUNT, policy.freeBooksPerCategoryCount)
            .apply()
        _bookUnlockMode.value = policy.unlockMode
        _allowBookRewardAdUnlock.value = policy.allowRewardedAdUnlock
        _bookRewardUnlockHours.value = policy.rewardUnlockHours
        _freeBooksPerCategoryCount.value = policy.freeBooksPerCategoryCount
        _unlockedModuleUpdates.value = System.currentTimeMillis()
    }

    // -------------------------------------------------------------
    // Live Translate Policy & Trial (Controlled via Firebase Firestore & Admin Panel)
    // -------------------------------------------------------------
    private val _liveTranslateAccessMode = MutableStateFlow(
        prefs.getString(KEY_LIVE_TRANSLATE_ACCESS_MODE, LiveTranslatePolicy.MODE_TRIAL_AND_PAID) ?: LiveTranslatePolicy.MODE_TRIAL_AND_PAID
    )
    val liveTranslateAccessMode: StateFlow<String> = _liveTranslateAccessMode.asStateFlow()

    private val _liveTranslateTrialDays = MutableStateFlow(
        prefs.getInt(KEY_LIVE_TRANSLATE_TRIAL_DAYS, 3)
    )
    val liveTranslateTrialDays: StateFlow<Int> = _liveTranslateTrialDays.asStateFlow()

    private val _liveTranslateAllowAds = MutableStateFlow(
        prefs.getBoolean(KEY_LIVE_TRANSLATE_ALLOW_ADS, true)
    )
    val liveTranslateAllowAds: StateFlow<Boolean> = _liveTranslateAllowAds.asStateFlow()

    private val _liveTranslateInterstitialFreq = MutableStateFlow(
        prefs.getInt(KEY_LIVE_TRANSLATE_INTERSTITIAL_FREQ, 5)
    )
    val liveTranslateInterstitialFreq: StateFlow<Int> = _liveTranslateInterstitialFreq.asStateFlow()

    private val _liveTranslateTrialStartTime = MutableStateFlow(
        prefs.getLong(KEY_LIVE_TRANSLATE_TRIAL_START_TIME, 0L)
    )
    val liveTranslateTrialStartTime: StateFlow<Long> = _liveTranslateTrialStartTime.asStateFlow()

    fun getLiveTranslatePolicy(): LiveTranslatePolicy {
        return LiveTranslatePolicy(
            accessMode = _liveTranslateAccessMode.value,
            trialDays = _liveTranslateTrialDays.value,
            allowAdsDuringTrial = _liveTranslateAllowAds.value,
            interstitialFrequency = _liveTranslateInterstitialFreq.value
        )
    }

    fun saveLiveTranslatePolicy(policy: LiveTranslatePolicy) {
        prefs.edit()
            .putString(KEY_LIVE_TRANSLATE_ACCESS_MODE, policy.accessMode)
            .putInt(KEY_LIVE_TRANSLATE_TRIAL_DAYS, policy.trialDays)
            .putBoolean(KEY_LIVE_TRANSLATE_ALLOW_ADS, policy.allowAdsDuringTrial)
            .putInt(KEY_LIVE_TRANSLATE_INTERSTITIAL_FREQ, policy.interstitialFrequency)
            .apply()
        _liveTranslateAccessMode.value = policy.accessMode
        _liveTranslateTrialDays.value = policy.trialDays
        _liveTranslateAllowAds.value = policy.allowAdsDuringTrial
        _liveTranslateInterstitialFreq.value = policy.interstitialFrequency
    }

    /**
     * Initializes the user's trial start time if not already set.
     */
    fun ensureLiveTranslateTrialStarted(): Long {
        val current = _liveTranslateTrialStartTime.value
        if (current > 0L) return current
        val now = System.currentTimeMillis()
        prefs.edit().putLong(KEY_LIVE_TRANSLATE_TRIAL_START_TIME, now).apply()
        _liveTranslateTrialStartTime.value = now
        return now
    }

    /**
     * Checks if the 3-day (or admin-configured) trial is currently active.
     */
    fun isLiveTranslateTrialActive(): Boolean {
        if (hasAnyCoursePurchased()) return true
        if (_liveTranslateAccessMode.value.equals(LiveTranslatePolicy.MODE_FREE_FOR_ALL, ignoreCase = true)) return true
        if (_liveTranslateAccessMode.value.equals(LiveTranslatePolicy.MODE_PAID_ONLY, ignoreCase = true)) return false

        // In trial_and_paid mode:
        val trialDays = _liveTranslateTrialDays.value.coerceAtLeast(1)
        val durationMs = trialDays * 24L * 60L * 60L * 1000L
        val startTime = _liveTranslateTrialStartTime.value
        if (startTime <= 0L) return true // Eligible to start trial
        val elapsed = System.currentTimeMillis() - startTime
        return elapsed < durationMs
    }

    /**
     * Returns remaining trial time in days and hours (days, hours).
     */
    fun getLiveTranslateTrialRemainingTime(): Pair<Long, Long> {
        if (hasAnyCoursePurchased()) return Pair(999L, 0L)
        val trialDays = _liveTranslateTrialDays.value.coerceAtLeast(1)
        val durationMs = trialDays * 24L * 60L * 60L * 1000L
        val startTime = _liveTranslateTrialStartTime.value
        if (startTime <= 0L) return Pair(trialDays.toLong(), 0L)
        val remainingMs = durationMs - (System.currentTimeMillis() - startTime)
        if (remainingMs <= 0L) return Pair(0L, 0L)
        val remDays = remainingMs / (24L * 60L * 60L * 1000L)
        val remHours = (remainingMs % (24L * 60L * 60L * 1000L)) / (60L * 60L * 1000L)
        return Pair(remDays, remHours)
    }

    /**
     * Whether user has access to Live Translate (either paid owner, trial active, or free for all).
     */
    fun isLiveSpokenAccessible(): Boolean {
        if (hasAnyCoursePurchased()) return true
        val mode = _liveTranslateAccessMode.value
        if (mode.equals(LiveTranslatePolicy.MODE_FREE_FOR_ALL, ignoreCase = true)) return true
        if (mode.equals(LiveTranslatePolicy.MODE_PAID_ONLY, ignoreCase = true)) return false
        return isLiveTranslateTrialActive()
    }

    /**
     * Whether ads should be displayed to this user in Live Translate.
     * Paid course owners NEVER see ads. Free trial / unpaid users see ads if admin allowed.
     */
    fun shouldShowLiveTranslateAds(): Boolean {
        if (hasAnyCoursePurchased()) return false
        return _liveTranslateAllowAds.value
    }

    // -------------------------------------------------------------
    // App Pricing & Referral Bonuses (Controlled via Firebase Firestore)
    // -------------------------------------------------------------
    private fun parsePackagePrices(raw: String?): Map<String, Double> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split("|").mapNotNull { entry ->
            val parts = entry.split("=")
            if (parts.size == 2) {
                val key = parts[0].trim()
                val value = parts[1].trim().toDoubleOrNull()
                if (key.isNotBlank() && value != null) key to value else null
            } else null
        }.toMap()
    }

    private fun serializePackagePrices(map: Map<String, Double>): String =
        map.entries.joinToString("|") { (k, v) -> "${k.trim()}=$v" }

    private fun parseUpdateFeatures(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return AppPricingConfig.DEFAULT_UPDATE_FEATURES
        return raw.split("\u001F").map { it.trim() }.filter { it.isNotBlank() }
            .ifEmpty { AppPricingConfig.DEFAULT_UPDATE_FEATURES }
    }

    private val _pricingConfig = MutableStateFlow(
        AppPricingConfig(
            megaBundlePrice = prefs.getFloat(KEY_PRICE_MEGA_BUNDLE, 300f).toDouble(),
            singleCoursePrice = prefs.getFloat(KEY_PRICE_SINGLE_COURSE, 100f).toDouble(),
            bundleReferralBonus = prefs.getFloat(KEY_BONUS_BUNDLE_REFERRAL, 40f).toDouble(),
            singleReferralBonus = prefs.getFloat(KEY_BONUS_SINGLE_REFERRAL, 20f).toDouble(),
            minWithdrawalAmount = prefs.getFloat(KEY_MIN_WITHDRAWAL_AMOUNT, 100f).toDouble(),
            packagePrices = parsePackagePrices(prefs.getString(KEY_PACKAGE_PRICES_MAP, null)),
            referralMessageTemplate = prefs.getString(KEY_REFERRAL_MESSAGE_TEMPLATE, "") ?: "",
            playStoreAppTitle = prefs.getString(KEY_PLAY_STORE_APP_TITLE, AppPricingConfig.DEFAULT_PLAY_STORE_TITLE) ?: AppPricingConfig.DEFAULT_PLAY_STORE_TITLE,
            playStoreAppUrl = prefs.getString(KEY_PLAY_STORE_APP_URL, AppPricingConfig.DEFAULT_PLAY_STORE_URL) ?: AppPricingConfig.DEFAULT_PLAY_STORE_URL,
            minRequiredVersionCode = prefs.getInt(KEY_MIN_REQUIRED_VERSION_CODE, 1),
            latestVersionCode = prefs.getInt(KEY_LATEST_VERSION_CODE, 1),
            latestVersionName = prefs.getString(KEY_LATEST_VERSION_NAME, com.gigabyte.bookstore.BuildConfig.VERSION_NAME) ?: com.gigabyte.bookstore.BuildConfig.VERSION_NAME,
            isForceUpdateRequired = prefs.getBoolean(KEY_FORCE_UPDATE_REQUIRED, false),
            updateTitle = prefs.getString(KEY_UPDATE_TITLE, AppPricingConfig.DEFAULT_UPDATE_TITLE) ?: AppPricingConfig.DEFAULT_UPDATE_TITLE,
            updateMessage = prefs.getString(KEY_UPDATE_MESSAGE, AppPricingConfig.DEFAULT_UPDATE_MESSAGE) ?: AppPricingConfig.DEFAULT_UPDATE_MESSAGE,
            updateFeatures = parseUpdateFeatures(prefs.getString(KEY_UPDATE_FEATURES_LIST, null))
        )
    )
    val pricingConfig: StateFlow<AppPricingConfig> = _pricingConfig.asStateFlow()

    fun getPricingConfig(): AppPricingConfig = _pricingConfig.value

    fun savePricingConfig(config: AppPricingConfig) {
        prefs.edit()
            .putFloat(KEY_PRICE_MEGA_BUNDLE, config.megaBundlePrice.toFloat())
            .putFloat(KEY_PRICE_SINGLE_COURSE, config.singleCoursePrice.toFloat())
            .putFloat(KEY_BONUS_BUNDLE_REFERRAL, config.bundleReferralBonus.toFloat())
            .putFloat(KEY_BONUS_SINGLE_REFERRAL, config.singleReferralBonus.toFloat())
            .putFloat(KEY_MIN_WITHDRAWAL_AMOUNT, config.minWithdrawalAmount.toFloat())
            .putString(KEY_PACKAGE_PRICES_MAP, serializePackagePrices(config.packagePrices))
            .putString(KEY_REFERRAL_MESSAGE_TEMPLATE, config.referralMessageTemplate)
            .putString(KEY_PLAY_STORE_APP_TITLE, config.playStoreAppTitle)
            .putString(KEY_PLAY_STORE_APP_URL, config.playStoreAppUrl)
            .putInt(KEY_MIN_REQUIRED_VERSION_CODE, config.minRequiredVersionCode)
            .putInt(KEY_LATEST_VERSION_CODE, config.latestVersionCode)
            .putString(KEY_LATEST_VERSION_NAME, config.latestVersionName)
            .putBoolean(KEY_FORCE_UPDATE_REQUIRED, config.isForceUpdateRequired)
            .putString(KEY_UPDATE_TITLE, config.updateTitle)
            .putString(KEY_UPDATE_MESSAGE, config.updateMessage)
            .putString(KEY_UPDATE_FEATURES_LIST, config.updateFeatures.joinToString("\u001F"))
            .apply()
        _pricingConfig.value = config
    }

    // -------------------------------------------------------------
    // Course Module Unlocking (24-Hour Pass via Rewarded Video Ads)
    // -------------------------------------------------------------
    private val _unlockedModuleUpdates = MutableStateFlow(0L)
    val unlockedModuleUpdates: StateFlow<Long> = _unlockedModuleUpdates.asStateFlow()

    fun isCourseModuleUnlocked(partOrder: Int, partId: String, courseType: String = ""): Boolean {
        // 0. Quran Learning course is 100% free for everyone forever (Waqf)
        val cleanCourse = courseType.trim().lowercase()
        val cleanPart = partId.trim().lowercase()
        if (cleanCourse == "quran" || cleanCourse.startsWith("qr") || cleanCourse.contains("quran") || cleanPart.startsWith("qr-") || cleanPart.contains("quran")) {
            return true
        }

        // 1. Part 1 of any course is free trial preview for all users
        if (partOrder <= 1) {
            return true
        }

        // 2. Admins or Mega Bundle owners have every course & module unlocked permanently
        if (_isAdmin.value || _unlockedBundles.value.contains("mega_bundle")) {
            return true
        }

        // 3. User must have this specific course unlocked in unlockedBundles
        val bundleId = getCourseBundleId(courseType, partId)
        if (_unlockedBundles.value.contains(bundleId)) {
            return true
        }

        // 4. If policy is paid-only or reward ads are disallowed, trial passes cannot be used
        if (!isRewardAdUnlockAllowed()) {
            return false
        }

        // 5. Temporary pass check via rewarded video ad
        val unlockedAt = prefs.getLong("unlocked_module_ts_$partId", 0L)
        if (unlockedAt <= 0L) return false

        val durationMs = (_rewardUnlockHours.value.toLong().coerceAtLeast(1L)) * 60 * 60 * 1000L
        val elapsed = System.currentTimeMillis() - unlockedAt
        val isStillValid = elapsed < durationMs
        return isStillValid
    }

    fun getCourseModuleRemainingMillis(partId: String): Long {
        if (!isRewardAdUnlockAllowed()) return 0L
        val unlockedAt = prefs.getLong("unlocked_module_ts_$partId", 0L)
        if (unlockedAt <= 0L) return 0L
        val durationMs = (_rewardUnlockHours.value.toLong().coerceAtLeast(1L)) * 60 * 60 * 1000L
        val remaining = durationMs - (System.currentTimeMillis() - unlockedAt)
        return if (remaining > 0L) remaining else 0L
    }

    fun unlockCourseModuleFor24Hours(partId: String) {
        prefs.edit().putLong("unlocked_module_ts_$partId", System.currentTimeMillis()).apply()
        _unlockedModuleUpdates.value = System.currentTimeMillis()
    }

    fun isBookUnlockedForReading(bookId: String, isCategoryFree: Boolean = false): Boolean {
        if (_isAdmin.value) return true
        if (_unlockedBundles.value.contains("mega_bundle")) return true
        if (_unlockedBundles.value.contains("audiobook_bundle")) return true
        if (_unlockedBundles.value.contains(normalizeBundleId(bookId))) return true
        if (isCategoryFree) return true

        if (isBookRewardAdUnlockAllowed()) {
            val remaining = getBookRemainingMillis(bookId)
            if (remaining > 0L) return true
        }
        return false
    }

    /**
     * Google Drive PDF access is strictly reserved for paid/premium users (or admins).
     * Watching temporary reward ads does NOT unlock Drive PDF downloads.
     */
    fun isPdfUnlocked(bookId: String? = null): Boolean {
        if (_isAdmin.value) return true
        if (_unlockedBundles.value.contains("mega_bundle")) return true
        if (_unlockedBundles.value.contains("audiobook_bundle")) return true
        if (bookId != null && _unlockedBundles.value.contains(normalizeBundleId(bookId))) return true
        return false
    }

    fun getBookRemainingMillis(bookId: String): Long {
        if (!isBookRewardAdUnlockAllowed()) return 0L
        val unlockedAt = prefs.getLong("unlocked_book_ts_$bookId", 0L)
        if (unlockedAt <= 0L) return 0L
        val durationMs = (_bookRewardUnlockHours.value.toLong().coerceAtLeast(1L)) * 60 * 60 * 1000L
        val remaining = durationMs - (System.currentTimeMillis() - unlockedAt)
        return if (remaining > 0L) remaining else 0L
    }

    fun unlockBookFor24Hours(bookId: String) {
        prefs.edit().putLong("unlocked_book_ts_$bookId", System.currentTimeMillis()).apply()
        _unlockedModuleUpdates.value = System.currentTimeMillis()
    }

    private val _userEmail = MutableStateFlow(prefs.getString(KEY_USER_EMAIL, "") ?: "")
    val userEmail: StateFlow<String> = _userEmail.asStateFlow()

    private val _userName = MutableStateFlow(prefs.getString(KEY_USER_NAME, "") ?: "")
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _userInstitute = MutableStateFlow(prefs.getString(KEY_USER_INSTITUTE, "") ?: "")
    val userInstitute: StateFlow<String> = _userInstitute.asStateFlow()

    private val _userAddress = MutableStateFlow(prefs.getString(KEY_USER_ADDRESS, "") ?: "")
    val userAddress: StateFlow<String> = _userAddress.asStateFlow()

    private val _userPhone = MutableStateFlow(prefs.getString(KEY_USER_PHONE, "") ?: "")
    val userPhone: StateFlow<String> = _userPhone.asStateFlow()

    private val _deviceId = MutableStateFlow(prefs.getString(KEY_DEVICE_ID, "") ?: "")
    val deviceId: StateFlow<String> = _deviceId.asStateFlow()

    private val _userStatus = MutableStateFlow(prefs.getString(KEY_USER_STATUS, "trial") ?: "trial")
    val userStatus: StateFlow<String> = _userStatus.asStateFlow()

    private val _userBalance = MutableStateFlow(prefs.getFloat(KEY_USER_BALANCE, 0.0f).toDouble())
    val userBalance: StateFlow<Double> = _userBalance.asStateFlow()

    private val _referralCode = MutableStateFlow(prefs.getString(KEY_REFERRAL_CODE, "") ?: "")
    val referralCode: StateFlow<String> = _referralCode.asStateFlow()

    private val _isAdmin = MutableStateFlow(prefs.getBoolean(KEY_IS_ADMIN, false))
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _walletPin = MutableStateFlow(prefs.getString(KEY_WALLET_PIN, "") ?: "")
    val walletPin: StateFlow<String> = _walletPin.asStateFlow()

    fun getWalletPin(): String = _walletPin.value

    fun saveWalletPin(pin: String) {
        prefs.edit().putString(KEY_WALLET_PIN, pin).apply()
        _walletPin.value = pin
    }

    fun setIsAdmin(isAdmin: Boolean) {
        prefs.edit().putBoolean(KEY_IS_ADMIN, isAdmin).apply()
        _isAdmin.value = isAdmin
    }

    fun saveUserSession(
        name: String,
        email: String,
        institute: String,
        address: String,
        phone: String?,
        deviceId: String,
        status: String = "trial",
        balance: Double = 0.0,
        referralCode: String = "",
        referredBy: String? = null,
        walletPin: String = "",
        createdAt: String = "",
        lastLoginAt: String = ""
    ) {
        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .putBoolean(KEY_IS_GUEST_MODE, false)
            .putString(KEY_USER_NAME, name)
            .putString(KEY_USER_EMAIL, email)
            .putString(KEY_USER_INSTITUTE, institute)
            .putString(KEY_USER_ADDRESS, address)
            .putString(KEY_USER_PHONE, phone ?: "")
            .putString(KEY_DEVICE_ID, deviceId)
            .putString(KEY_USER_STATUS, status)
            .putFloat(KEY_USER_BALANCE, balance.toFloat())
            .putString(KEY_REFERRAL_CODE, referralCode)
            .putString(KEY_REFERRED_BY, referredBy ?: "")
            .putString(KEY_WALLET_PIN, walletPin)
            .putString(KEY_CREATED_AT, createdAt)
            .putString(KEY_LAST_LOGIN_AT, lastLoginAt)
            .apply()

        _isLoggedIn.value = true
        _isGuestMode.value = false
        _userName.value = name
        _userEmail.value = email
        _userInstitute.value = institute
        _userAddress.value = address
        _userPhone.value = phone ?: ""
        _deviceId.value = deviceId
        _userStatus.value = status
        _userBalance.value = balance
        _referralCode.value = referralCode
        _walletPin.value = walletPin
    }

    fun updateReferralCode(code: String) {
        prefs.edit().putString(KEY_REFERRAL_CODE, code).apply()
        _referralCode.value = code
    }

    fun updateProfile(name: String, institute: String, address: String, phone: String?) {
        prefs.edit()
            .putString(KEY_USER_NAME, name)
            .putString(KEY_USER_INSTITUTE, institute)
            .putString(KEY_USER_ADDRESS, address)
            .putString(KEY_USER_PHONE, phone ?: "")
            .apply()

        _userName.value = name
        _userInstitute.value = institute
        _userAddress.value = address
        _userPhone.value = phone ?: ""
    }


    fun updateUserStatus(status: String, balance: Double, lastLoginDate: String = "") {
        val editor = prefs.edit()
            .putString(KEY_USER_STATUS, status)
            .putFloat(KEY_USER_BALANCE, balance.toFloat())

        if (lastLoginDate.isNotBlank()) {
            editor.putString(KEY_LAST_LOGIN_AT, lastLoginDate)
        }
        editor.apply()

        _userStatus.value = status
        _userBalance.value = balance
    }

    fun updateUserBalance(balance: Double) {
        prefs.edit().putFloat(KEY_USER_BALANCE, balance.toFloat()).apply()
        _userBalance.value = balance
    }

    fun getStoredDeviceId(): String = prefs.getString(KEY_DEVICE_ID, "") ?: ""

    fun clearUserSession() {
        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, false)
            .putBoolean(KEY_IS_GUEST_MODE, true)
            .remove(KEY_USER_NAME)
            .remove(KEY_USER_EMAIL)
            .remove(KEY_USER_INSTITUTE)
            .remove(KEY_USER_ADDRESS)
            .remove(KEY_USER_PHONE)
            .remove(KEY_DEVICE_ID)
            .remove(KEY_CREATED_AT)
            .remove(KEY_LAST_LOGIN_AT)
            .remove(KEY_USER_STATUS)
            .remove(KEY_USER_BALANCE)
            .remove(KEY_REFERRAL_CODE)
            .remove(KEY_REFERRED_BY)
            .remove(KEY_UNLOCKED_BUNDLES)
            .remove(KEY_BOOKMARKED_BOOKS)
            .remove(KEY_IS_ADMIN)
            .remove(KEY_WALLET_PIN)
            .apply()

        _isLoggedIn.value = false
        _isGuestMode.value = true
        _userName.value = ""
        _userEmail.value = ""
        _userInstitute.value = ""
        _userAddress.value = ""
        _userPhone.value = ""
        _deviceId.value = ""
        _userStatus.value = "trial"
        _userBalance.value = 0.0
        _referralCode.value = ""
        _unlockedBundles.value = emptySet()
        _bookmarkedBookIds.value = emptySet()
        _isAdmin.value = false
        _walletPin.value = ""
    }

    fun getPdfLastReadPage(bookId: String): Int {
        return prefs.getInt("pdf_last_page_$bookId", 0)
    }

    fun setPdfLastReadPage(bookId: String, page: Int) {
        prefs.edit().putInt("pdf_last_page_$bookId", page.coerceAtLeast(0)).apply()
    }

    fun getReaderLastReadIndex(bookId: String): Int {
        return prefs.getInt("reader_last_index_$bookId", 0)
    }

    fun getReaderLastReadOffset(bookId: String): Int {
        return prefs.getInt("reader_last_offset_$bookId", 0)
    }

    fun setReaderLastReadPosition(bookId: String, index: Int, offset: Int) {
        prefs.edit()
            .putInt("reader_last_index_$bookId", index.coerceAtLeast(0))
            .putInt("reader_last_offset_$bookId", offset.coerceAtLeast(0))
            .apply()
    }

    fun getLastBooksCatalogSyncTime(): Long {
        return prefs.getLong("last_books_catalog_sync_time", 0L)
    }

    fun setLastBooksCatalogSyncTime(timeMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong("last_books_catalog_sync_time", timeMs).apply()
    }

    fun getLastHomeCatalogSyncTime(): Long {
        return prefs.getLong("last_home_catalog_sync_time", 0L)
    }

    fun setLastHomeCatalogSyncTime(timeMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong("last_home_catalog_sync_time", timeMs).apply()
    }

    fun clearCatalogSyncTimestamps() {
        prefs.edit()
            .remove("last_books_catalog_sync_time")
            .remove("last_home_catalog_sync_time")
            .apply()
    }

    // --- Persisted Full-Screen Ad Frequency Capping & Cooldowns ---

    private fun todayDateKey(): String {
        val cal = java.util.Calendar.getInstance()
        return "${cal.get(java.util.Calendar.YEAR)}-${cal.get(java.util.Calendar.MONTH) + 1}-${cal.get(java.util.Calendar.DAY_OF_MONTH)}"
    }

    fun getLastFullScreenAdAtMs(): Long = prefs.getLong("ad_last_fullscreen_ms", 0L)

    fun setLastFullScreenAdAtMs(timeMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong("ad_last_fullscreen_ms", timeMs).apply()
    }

    fun getLastInterstitialAdAtMs(): Long = prefs.getLong("ad_last_interstitial_ms", 0L)

    fun setLastInterstitialAdAtMs(timeMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong("ad_last_interstitial_ms", timeMs).apply()
    }

    fun getLastAppOpenAdAtMs(): Long = prefs.getLong("ad_last_app_open_ms", 0L)

    fun setLastAppOpenAdAtMs(timeMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong("ad_last_app_open_ms", timeMs).apply()
    }

    fun getTodayInterstitialCount(): Int {
        val today = todayDateKey()
        if (prefs.getString("ad_interstitial_count_date", "") != today) return 0
        return prefs.getInt("ad_interstitial_count", 0)
    }

    fun incrementTodayInterstitialCount() {
        val today = todayDateKey()
        val current = getTodayInterstitialCount()
        prefs.edit()
            .putString("ad_interstitial_count_date", today)
            .putInt("ad_interstitial_count", current + 1)
            .apply()
    }

    fun getTodayAppOpenCount(): Int {
        val today = todayDateKey()
        if (prefs.getString("ad_app_open_count_date", "") != today) return 0
        return prefs.getInt("ad_app_open_count", 0)
    }

    fun incrementTodayAppOpenCount() {
        val today = todayDateKey()
        val current = getTodayAppOpenCount()
        prefs.edit()
            .putString("ad_app_open_count_date", today)
            .putInt("ad_app_open_count", current + 1)
            .apply()
    }
}

