package com.gigabyte.bookstore.learning.data.content

import android.content.Context
import androidx.room.withTransaction
import com.gigabyte.bookstore.learning.data.db.ContentMetaEntity
import com.gigabyte.bookstore.learning.data.db.ItemEntity
import com.gigabyte.bookstore.learning.data.db.LearningDatabase
import com.gigabyte.bookstore.learning.data.db.LessonEntity
import com.gigabyte.bookstore.learning.data.db.PartEntity
import com.gigabyte.bookstore.learning.domain.model.LadderStep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.HashingSource
import okio.blackholeSink
import okio.buffer
import okio.source
import java.io.InputStream

/**
 * Imports the bundled ESCB JSON into [LearningDatabase] (plan §1.1).
 *
 * Runs on first launch, and again only when the app was updated *and* the asset bytes changed.
 * Content tables are replaced in one transaction; progress tables are never touched.
 */
class ContentImporter(
    private val context: Context,
    private val database: LearningDatabase,
    private val appVersionCode: Int,
    private val assetNames: List<String> = ASSET_NAMES,
    private val openAsset: (String) -> java.io.InputStream = { context.assets.open(it) }
) {

    private val dao = database.learningDao()

    /** Returns true if an import ran. [onProgress] gets (lessonsImported, totalLessons or 0). */
    suspend fun ensureImported(onProgress: (Int, Int) -> Unit = { _, _ -> }): Boolean = withContext(Dispatchers.IO) {
        val meta = dao.getMeta()
        val hash = hashAssets()
        val needsMultiCourseMigration = assetNames == ASSET_NAMES && dao.getPart("jp-foundations-p1") == null
        val needsUrduMigration = assetNames == ASSET_NAMES && (
            dao.getPart("ur-a2-01") == null ||
            dao.getPart("ur-b1-01") == null ||
            dao.getPart("ur-b2-01") == null ||
            dao.getPart("ur-c1-01") == null ||
            dao.getPart("ur-sp-01") == null ||
            dao.getLesson("ur-a2-01-l04") == null ||
            dao.getLesson("ur-b1-01-l04") == null
        )
        val needsGermanMigration = assetNames == ASSET_NAMES && (
            dao.getPart("de-a2-01") == null ||
            dao.getPart("de-b1-01") == null ||
            dao.getPart("de-b2-01") == null ||
            dao.getPart("de-sp-01") == null
        )
        val needsHindiMigration = assetNames == ASSET_NAMES && (
            dao.getPart("hi-a2-01") == null ||
            dao.getPart("hi-b1-01") == null ||
            dao.getPart("hi-b2-01") == null ||
            dao.getPart("hi-sp-01") == null
        )
        val needsJapaneseMigration = assetNames == ASSET_NAMES && (
            dao.getPart("jp-n4-01") == null ||
            dao.getPart("jp-n3-01") == null ||
            dao.getPart("jp-n2-01") == null
        )
        val needsEnglishMigration = assetNames == ASSET_NAMES && (
            dao.getPart("en-a1-01") == null ||
            dao.getLesson("en-a1-01-l04") == null ||
            dao.getPart("en-a2-01") == null ||
            dao.getLesson("en-a2-01-l04") == null ||
            dao.getPart("en-b1-01") == null ||
            dao.getLesson("en-b1-01-l04") == null ||
            dao.getPart("en-b2-01") == null ||
            dao.getLesson("en-b2-01-l04") == null
        )
        val needsRegionalBanglaMigration = assetNames == ASSET_NAMES && (
            dao.getPart("bd-thm-01") == null ||
            dao.getPart("bd-thm-04") == null ||
            dao.getPart("bd-thm-08") == null ||
            dao.getPart("bd-ctg-01") != null
        )
        val needsQuranMigration = assetNames == ASSET_NAMES && (
            dao.getPart("qr-p1-u01") == null ||
            dao.getPart("qr-p4-u08") == null
        )
        val needsChineseMigration = assetNames == ASSET_NAMES && (
            dao.getPart("zh-hsk1-01") == null ||
                dao.getPart("zh-hsk2-01") == null ||
                dao.getPart("zh-hsk3-01") == null ||
                dao.getPart("zh-hsk4-01") == null ||
                dao.getPart("zh-sp-01") == null
            )
        val needsArabicSpokenMigration = assetNames == ASSET_NAMES && (
            dao.getPart("ar-std-01") == null ||
                dao.getPart("ar-a2-01") == null ||
                dao.getPart("ar-b1-01") == null ||
                dao.getPart("ar-b2-01") == null ||
                dao.getPart("ar-sp-01") == null
            )
        val needsKoreanSpokenMigration = assetNames == ASSET_NAMES && (
            dao.getPart("ko-std-01") == null ||
                dao.getPart("ko-a2-01") == null ||
                dao.getPart("ko-b1-01") == null ||
                dao.getPart("ko-b2-01") == null ||
                dao.getPart("ko-sp-01") == null
            )
        when {
            meta == null || needsMultiCourseMigration || needsUrduMigration || needsGermanMigration || needsHindiMigration || needsJapaneseMigration || needsEnglishMigration || needsRegionalBanglaMigration || needsQuranMigration || needsChineseMigration || needsArabicSpokenMigration || needsKoreanSpokenMigration -> {
                import(onProgress, expectedHash = hash)
                true
            }
            meta.contentHash != hash -> {
                // Content asset changed: re-import content and update hash
                import(onProgress, expectedHash = hash)
                true
            }
            meta.appVersionCode != appVersionCode -> {
                dao.upsertMeta(meta.copy(appVersionCode = appVersionCode))
                false
            }
            else -> false
        }
    }

    private suspend fun import(onProgress: (Int, Int) -> Unit, expectedHash: String) {
        val parser = EscbJsonParser()
        database.withTransaction {
            dao.clearItems()
            dao.clearLessons()
            dao.clearParts()

            var totalLessons = 0
            var imported = 0
            var failedAssets = 0
            var primaryHeader: CourseHeader? = null

            for (assetName in assetNames) {
                try {
                    openAsset(assetName).source().buffer().use { buffered ->
                        val header = parser.parse(buffered, object : EscbContentSink {
                            override suspend fun onTotalLessons(total: Int) {
                                totalLessons += total
                                onProgress(imported, totalLessons)
                            }

                            override suspend fun onPart(part: PartEntity) {
                                dao.insertParts(listOf(part))
                            }

                            override suspend fun onLesson(lesson: LessonEntity, items: List<ItemEntity>) {
                                dao.insertLessons(listOf(lesson))
                                if (items.isNotEmpty()) dao.insertItems(items)
                                imported++
                                if (imported % 15 == 0 || imported == totalLessons) {
                                    onProgress(imported, totalLessons)
                                }
                            }
                        })
                        if (primaryHeader == null) {
                            primaryHeader = header
                        }
                    }
                } catch (e: Exception) {
                    failedAssets++
                    android.util.Log.e("ContentImporter", "Failed to import $assetName", e)
                }
            }

            // Only persist contentHash if every bundled asset imported cleanly; otherwise leave blank so next launch retries
            dao.upsertMeta(
                ContentMetaEntity(
                    schemaVersion = primaryHeader?.schemaVersion ?: 1,
                    contentHash = if (failedAssets == 0) expectedHash else "",
                    appVersionCode = appVersionCode,
                    ladder = LadderStep.encode(primaryHeader?.ladder ?: LadderStep.DEFAULT),
                    titleBn = "স্পোকেন ইংলিশ মাস্টারক্লাস",
                    titleTarget = "Spoken English Masterclass",
                    importedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private fun hashAssets(): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        for (name in assetNames) {
            try {
                openAsset(name).use { input ->
                    val buf = ByteArray(8192)
                    var read: Int
                    while (input.read(buf).also { read = it } != -1) {
                        md.update(buf, 0, read)
                    }
                }
            } catch (e: Exception) {
                md.update(name.toByteArray())
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val ASSET_NAME = "spoken_english_foundations.json"
        val ASSET_NAMES = listOf(
            "spoken_english_standard_a1.json",
            "spoken_english_standard_a2.json",
            "spoken_english_standard_b1.json",
            "spoken_english_standard_b2.json",
            "spoken_english_foundations.json",
            "spoken_english_past_tense.json",
            "spoken_english_future_tense.json",
            "spoken_japanese_standard_n5.json",
            "spoken_japanese_standard_n4.json",
            "spoken_japanese_standard_n3.json",
            "spoken_japanese_standard_n2.json",
            "spoken_urdu_standard_a1.json",
            "spoken_urdu_standard_a2.json",
            "spoken_urdu_standard_b1.json",
            "spoken_urdu_standard_b2.json",
            "spoken_urdu_standard_c1.json",
            "spoken_urdu_specialist_pro.json",
            "spoken_hindi_standard_a1.json",
            "spoken_hindi_standard_a2.json",
            "spoken_hindi_standard_b1.json",
            "spoken_hindi_standard_b2.json",
            "spoken_hindi_specialist_pro.json",
            "spoken_german_standard_a1.json",
            "spoken_german_standard_a2.json",
            "spoken_german_standard_b1.json",
            "spoken_german_standard_b2.json",
            "spoken_german_specialist_pro.json",
            "spoken_japanese_foundations.json",
            "spoken_japanese_past_tense.json",
            "spoken_japanese_casual_fluency.json",
            "spoken_japanese_business_advanced.json",
            "spoken_bangla_regional_divisions.json",
            "quran_learning_noorani_complete.json",
            "spoken_chinese_standard_hsk1.json",
            "spoken_chinese_standard_hsk2.json",
            "spoken_chinese_standard_hsk3.json",
            "spoken_chinese_standard_hsk4.json",
            "spoken_chinese_specialist_pro.json",
            "spoken_arabic_standard_a1.json",
            "spoken_arabic_elementary_a2.json",
            "spoken_arabic_intermediate_b1.json",
            "spoken_arabic_upper_b2.json",
            "spoken_arabic_specialist_pro.json",
            "spoken_korean_standard_a1.json",
            "spoken_korean_elementary_a2.json",
            "spoken_korean_intermediate_b1.json",
            "spoken_korean_upper_b2.json",
            "spoken_korean_specialist_pro.json"
        )
    }
}
