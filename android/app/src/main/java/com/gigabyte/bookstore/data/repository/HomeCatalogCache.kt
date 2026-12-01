package com.gigabyte.bookstore.data.repository

import android.content.Context
import com.gigabyte.bookstore.data.models.AudioBundle
import com.gigabyte.bookstore.data.models.Course
import com.gigabyte.bookstore.data.models.CourseLesson
import com.gigabyte.bookstore.data.models.CourseModule
import com.gigabyte.bookstore.data.models.HeroBanner
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Lightweight local JSON cache for Home/Category catalog metadata (banners, bundles, courses)
 * stored permanently in filesDir/book-store/catalog so Firestore is only queried once per TTL
 * window (24h) or on explicit user refresh.
 */
class HomeCatalogCache(context: Context) {

    private val catalogDir: File = File(File(context.filesDir, "book-store"), "catalog").apply {
        if (!exists()) mkdirs()
    }

    private val bannersFile: File get() = File(catalogDir, "banners.json")
    private val bundlesFile: File get() = File(catalogDir, "bundles.json")
    private val coursesFile: File get() = File(catalogDir, "courses.json")

    private fun writeAtomically(target: File, content: String) {
        try {
            target.parentFile?.mkdirs()
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeText(content)
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun saveBanners(banners: List<HeroBanner>) {
        if (banners.isEmpty()) return
        val arr = JSONArray()
        for (b in banners) {
            arr.put(JSONObject().apply {
                put("id", b.id)
                put("title", b.title)
                put("subtitle", b.subtitle)
                put("tag", b.tag)
                put("tagColor", b.tagColor ?: "")
                put("imageUrl", b.imageUrl)
                put("actionType", b.actionType)
                put("targetId", b.targetId)
                put("order", b.order)
            })
        }
        writeAtomically(bannersFile, arr.toString())
    }

    fun loadBanners(): List<HeroBanner> {
        if (!bannersFile.exists() || bannersFile.length() == 0L) return emptyList()
        return try {
            val arr = JSONArray(bannersFile.readText())
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        HeroBanner(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            subtitle = o.optString("subtitle"),
                            tag = o.optString("tag"),
                            tagColor = o.optString("tagColor").takeIf { it.isNotBlank() },
                            imageUrl = o.optString("imageUrl"),
                            actionType = o.optString("actionType"),
                            targetId = o.optString("targetId"),
                            order = o.optInt("order", 0)
                        )
                    )
                }
            }.sortedBy { it.order }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun saveBundles(bundles: List<AudioBundle>) {
        if (bundles.isEmpty()) return
        val arr = JSONArray()
        for (b in bundles) {
            arr.put(JSONObject().apply {
                put("id", b.id)
                put("title", b.title)
                put("subtitle", b.subtitle ?: "")
                put("description", b.description ?: "")
                put("coverUrl", b.coverUrl ?: "")
                put("bookIds", JSONArray(b.bookIds))
                put("bookTitles", JSONArray(b.bookTitles))
                put("bookCount", b.bookCount)
                put("originalPrice", b.originalPrice)
                put("discountedPrice", b.discountedPrice)
                put("savingsPercentage", b.savingsPercentage)
                put("totalDurationHours", b.totalDurationHours)
                put("badge", b.badge)
                put("rating", b.rating)
                put("reviewCount", b.reviewCount)
                put("isFeatured", b.isFeatured)
            })
        }
        writeAtomically(bundlesFile, arr.toString())
    }

    fun loadBundles(): List<AudioBundle> {
        if (!bundlesFile.exists() || bundlesFile.length() == 0L) return emptyList()
        return try {
            val arr = JSONArray(bundlesFile.readText())
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val bookIdsArr = o.optJSONArray("bookIds")
                    val bookIds = buildList {
                        if (bookIdsArr != null) {
                            for (j in 0 until bookIdsArr.length()) {
                                bookIdsArr.optString(j).takeIf { it.isNotBlank() }?.let { add(it) }
                            }
                        }
                    }
                    val bookTitlesArr = o.optJSONArray("bookTitles")
                    val bookTitles = buildList {
                        if (bookTitlesArr != null) {
                            for (j in 0 until bookTitlesArr.length()) {
                                bookTitlesArr.optString(j).takeIf { it.isNotBlank() }?.let { add(it) }
                            }
                        }
                    }
                    add(
                        AudioBundle(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            subtitle = o.optString("subtitle").takeIf { it.isNotBlank() },
                            description = o.optString("description").takeIf { it.isNotBlank() },
                            coverUrl = o.optString("coverUrl").takeIf { it.isNotBlank() },
                            bookIds = bookIds,
                            bookTitles = bookTitles,
                            bookCount = o.optInt("bookCount", bookTitles.size),
                            originalPrice = o.optDouble("originalPrice", 0.0),
                            discountedPrice = o.optDouble("discountedPrice", 0.0),
                            savingsPercentage = o.optInt("savingsPercentage", 0),
                            totalDurationHours = o.optDouble("totalDurationHours", 0.0),
                            badge = o.optString("badge", "বান্ডেল অফার"),
                            rating = o.optDouble("rating", 5.0),
                            reviewCount = o.optInt("reviewCount", 0),
                            isFeatured = o.optBoolean("isFeatured", false)
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun saveCourses(courses: List<Course>) {
        if (courses.isEmpty()) return
        val arr = JSONArray()
        for (c in courses) {
            val modulesArr = JSONArray()
            for (m in c.modules) {
                val lessonsArr = JSONArray()
                for (l in m.lessons) {
                    lessonsArr.put(JSONObject().apply {
                        put("id", l.id)
                        put("title", l.title)
                        put("duration", l.duration)
                        put("content", l.content)
                        put("mdPath", l.mdPath ?: "")
                        put("audioUrl", l.audioUrl ?: "")
                        put("pdfUrl", l.pdfUrl ?: "")
                        put("isFree", l.isFree)
                    })
                }
                modulesArr.put(JSONObject().apply {
                    put("moduleTitle", m.moduleTitle)
                    put("lessons", lessonsArr)
                })
            }
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("title", c.title)
                put("subtitle", c.subtitle ?: "")
                put("language", c.language)
                put("level", c.level)
                put("instructor", c.instructor ?: "")
                put("description", c.description ?: "")
                put("thumbnailUrl", c.thumbnailUrl ?: "")
                put("bannerUrl", c.bannerUrl ?: "")
                put("totalHours", c.totalHours)
                put("lessonCount", c.lessonCount)
                put("rating", c.rating)
                put("enrolledCount", c.enrolledCount)
                put("originalPrice", c.originalPrice)
                put("discountedPrice", c.discountedPrice)
                put("isFree", c.isFree)
                put("tags", JSONArray(c.tags))
                put("modules", modulesArr)
            })
        }
        writeAtomically(coursesFile, arr.toString())
    }

    fun loadCourses(language: String? = null): List<Course> {
        if (!coursesFile.exists() || coursesFile.length() == 0L) return emptyList()
        return try {
            val arr = JSONArray(coursesFile.readText())
            val all = buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val tagsArr = o.optJSONArray("tags")
                    val tags = buildList {
                        if (tagsArr != null) {
                            for (j in 0 until tagsArr.length()) {
                                tagsArr.optString(j).takeIf { it.isNotBlank() }?.let { add(it) }
                            }
                        }
                    }
                    val modulesArr = o.optJSONArray("modules")
                    val modules = buildList {
                        if (modulesArr != null) {
                            for (mIdx in 0 until modulesArr.length()) {
                                val mo = modulesArr.getJSONObject(mIdx)
                                val lessonsArr = mo.optJSONArray("lessons")
                                val lessons = buildList {
                                    if (lessonsArr != null) {
                                        for (lIdx in 0 until lessonsArr.length()) {
                                            val lo = lessonsArr.getJSONObject(lIdx)
                                            add(
                                                CourseLesson(
                                                    id = lo.optString("id"),
                                                    title = lo.optString("title"),
                                                    duration = lo.optString("duration"),
                                                    content = lo.optString("content"),
                                                    mdPath = lo.optString("mdPath").takeIf { it.isNotBlank() },
                                                    audioUrl = lo.optString("audioUrl").takeIf { it.isNotBlank() },
                                                    pdfUrl = lo.optString("pdfUrl").takeIf { it.isNotBlank() },
                                                    isFree = lo.optBoolean("isFree", false)
                                                )
                                            )
                                        }
                                    }
                                }
                                add(CourseModule(moduleTitle = mo.optString("moduleTitle"), lessons = lessons))
                            }
                        }
                    }
                    add(
                        Course(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            subtitle = o.optString("subtitle").takeIf { it.isNotBlank() },
                            language = o.optString("language", "English"),
                            level = o.optString("level", "Beginner"),
                            instructor = o.optString("instructor").takeIf { it.isNotBlank() },
                            description = o.optString("description").takeIf { it.isNotBlank() },
                            thumbnailUrl = o.optString("thumbnailUrl").takeIf { it.isNotBlank() },
                            bannerUrl = o.optString("bannerUrl").takeIf { it.isNotBlank() },
                            totalHours = o.optDouble("totalHours", 0.0),
                            lessonCount = o.optInt("lessonCount", 0),
                            rating = o.optDouble("rating", 5.0),
                            enrolledCount = o.optInt("enrolledCount", 0),
                            originalPrice = o.optDouble("originalPrice", 0.0),
                            discountedPrice = o.optDouble("discountedPrice", 0.0),
                            isFree = o.optBoolean("isFree", false),
                            tags = tags,
                            modules = modules
                        )
                    )
                }
            }
            if (language.isNullOrBlank()) all else all.filter { it.language.equals(language, ignoreCase = true) }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun clearAll() {
        runCatching { bannersFile.delete() }
        runCatching { bundlesFile.delete() }
        runCatching { coursesFile.delete() }
    }
}
