package com.gigabyte.bookstore.data.models

/**
 * Model representing the dynamic Live Translate / Live Spoken Policy
 * controlled via Firebase Firestore (settings/live_translate_config) and Admin Panel.
 *
 * [MODE_TRIAL_AND_PAID]: Users get [trialDays] free trial with ads; after expiry, requires course purchase.
 * [MODE_PAID_ONLY]: Only paid course owners can access Live Translate.
 * [MODE_FREE_FOR_ALL]: Free for everyone with ads.
 */
data class LiveTranslatePolicy(
    val accessMode: String = MODE_TRIAL_AND_PAID,
    val trialDays: Int = 3,
    val allowAdsDuringTrial: Boolean = true,
    val interstitialFrequency: Int = 3,
    val updatedAt: String = "",
    val updatedBy: String = ""
) {
    val isPaidOnly: Boolean
        get() = accessMode.equals(MODE_PAID_ONLY, ignoreCase = true)

    val isFreeForAll: Boolean
        get() = accessMode.equals(MODE_FREE_FOR_ALL, ignoreCase = true)

    val isTrialAndPaid: Boolean
        get() = accessMode.equals(MODE_TRIAL_AND_PAID, ignoreCase = true)

    companion object {
        const val MODE_TRIAL_AND_PAID = "trial_and_paid"
        const val MODE_PAID_ONLY = "paid_only"
        const val MODE_FREE_FOR_ALL = "free_for_all"
    }
}
