package com.gigabyte.bookstore.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import com.gigabyte.bookstore.data.local.AudiobookDatabase
import com.gigabyte.bookstore.data.models.RemoteBook
import com.gigabyte.bookstore.data.preferences.AppPreferences
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class OfflineStorageStats(
    val coversBytes: Long = 0L,
    val coversCount: Int = 0,
    val markdownBytes: Long = 0L,
    val markdownCount: Int = 0,
    val imageCacheBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val lastSyncTimeMs: Long = 0L
)

sealed class SyncProgressState {
    object Idle : SyncProgressState()
    data class Syncing(
        val completedFiles: Int,
        val totalFiles: Int,
        val percentage: Int,
        val currentFileName: String,
        val userStatus: String
    ) : SyncProgressState()
    data class Completed(val books: List<RemoteBook>, val isFromCacheOnly: Boolean) : SyncProgressState()
    data class Error(val message: String) : SyncProgressState()
}

class BookSyncManager(
    private val context: Context,
    private val database: AudiobookDatabase,
    private val audiobookRepository: AudiobookRepository? = null,
    private val appPreferences: AppPreferences? = null
) {

    companion object {
        /** 24-hour catalog freshness window so Firestore is not queried repeatedly on every app open. */
        const val CATALOG_SYNC_TTL_MS = 24L * 60L * 60L * 1000L
        private const val MAX_COVER_WIDTH_PX = 480
        private const val COVER_WEBP_QUALITY = 80
    }

    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private val storage: FirebaseStorage by lazy { FirebaseStorage.getInstance() }
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val coverDownloadSemaphore = Semaphore(3)
    private val inFlightCoverDownloads = ConcurrentHashMap.newKeySet<String>()

    val homeCatalogCache: HomeCatalogCache by lazy { HomeCatalogCache(context) }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    private val booksDir: File by lazy {
        File(context.filesDir, "book-store").apply { if (!exists()) mkdirs() }
    }

    private val coversDir: File by lazy {
        File(booksDir, "covers").apply { if (!exists()) mkdirs() }
    }

    private val catalogFile: File by lazy {
        File(context.filesDir, "cached_catalog_books.json")
    }

    private val _syncState = MutableStateFlow<SyncProgressState>(SyncProgressState.Idle)
    val syncState: StateFlow<SyncProgressState> = _syncState.asStateFlow()

    private val _cachedBooks = MutableStateFlow<List<RemoteBook>>(emptyList())
    val cachedBooks: StateFlow<List<RemoteBook>> = _cachedBooks.asStateFlow()

    /** Book IDs (and slugs) currently marked as category-free preview books across BookCategoriesScreen & BookDetailsScreen. */
    private val _categoryFreeBookIds = MutableStateFlow<Set<String>>(emptySet())
    val categoryFreeBookIds: StateFlow<Set<String>> = _categoryFreeBookIds.asStateFlow()

    fun isBooksCatalogFresh(): Boolean {
        val lastSync = appPreferences?.getLastBooksCatalogSyncTime() ?: 0L
        if (lastSync <= 0L) return false
        val hasBooks = _cachedBooks.value.isNotEmpty() || (catalogFile.exists() && catalogFile.length() > 0L)
        return hasBooks && (System.currentTimeMillis() - lastSync) < CATALOG_SYNC_TTL_MS
    }

    fun isHomeCatalogFresh(): Boolean {
        val lastSync = appPreferences?.getLastHomeCatalogSyncTime() ?: 0L
        if (lastSync <= 0L) return false
        return (System.currentTimeMillis() - lastSync) < CATALOG_SYNC_TTL_MS
    }

    fun isBookOfflineReady(bookId: String): Boolean {
        val cleanId = bookId.removeSuffix("_full")
        val summaryFile = File(booksDir, "${cleanId}_summary.md")
        val fullFile = File(booksDir, "${cleanId}_full.md")
        return (summaryFile.exists() && summaryFile.length() > 0L) ||
            (fullFile.exists() && fullFile.length() > 0L)
    }

    private fun sanitizeFileKey(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._-]"), "_")

    fun getLocalCoverFile(bookId: String): File? {
        val cleanId = bookId.removeSuffix("_full")
        val safeId = sanitizeFileKey(cleanId)
        val candidates = listOf(
            File(coversDir, "$safeId.webp"),
            File(booksDir, "${cleanId}_cover.jpg"),
            File(booksDir, "${cleanId}_cover.png")
        )
        return candidates.firstOrNull { it.exists() && it.length() > 0L }
    }

    private fun attachLocalPaths(books: List<RemoteBook>): List<RemoteBook> {
        return books.map { book ->
            val coverLocal = getLocalCoverFile(book.id)
            val summaryLocal = File(booksDir, "${book.id}_summary.md").takeIf { it.exists() && it.length() > 0L }
            val fullLocal = File(booksDir, "${book.id}_full.md").takeIf { it.exists() && it.length() > 0L }
            val pdfLocal = File(booksDir, "${book.id}.pdf").takeIf { it.exists() && it.length() > 0L }
            book.copy(
                localCoverPath = coverLocal?.absolutePath ?: book.localCoverPath,
                localSummaryPath = summaryLocal?.absolutePath ?: book.localSummaryPath,
                localFullBookPath = fullLocal?.absolutePath ?: book.localFullBookPath,
                localPdfPath = pdfLocal?.absolutePath ?: book.localPdfPath
            )
        }
    }

    fun updateCachedBooks(books: List<RemoteBook>, persist: Boolean = true) {
        if (books.isNotEmpty()) {
            val enriched = attachLocalPaths(books)
            _cachedBooks.value = enriched
            if (persist) {
                backgroundScope.launch {
                    saveCatalogToDisk(enriched)
                }
            }
            prefetchMissingCovers(enriched)
        }
    }

    fun updateCategoryFreeBookIds(ids: Set<String>) {
        if (ids.isNotEmpty() || _categoryFreeBookIds.value.isNotEmpty()) {
            _categoryFreeBookIds.value = ids
        }
    }

    /**
     * Downloads a book's cover image ONCE, downscales it to max 480px width, compresses as WebP (~15-35 KB),
     * and saves it permanently in filesDir/book-store/covers/ so Firebase Storage is never hit again.
     */
    suspend fun ensureCoverSavedLocally(
        bookId: String,
        coverUrl: String?,
        coverPath: String? = null
    ): File? = withContext(Dispatchers.IO) {
        val cleanId = bookId.removeSuffix("_full")
        getLocalCoverFile(cleanId)?.let { return@withContext it }

        if (coverUrl.isNullOrBlank() && coverPath.isNullOrBlank()) return@withContext null
        if (!inFlightCoverDownloads.add(cleanId)) {
            return@withContext getLocalCoverFile(cleanId)
        }

        val safeId = sanitizeFileKey(cleanId)
        val rawTemp = File(coversDir, "$safeId.raw.tmp")
        val webpTemp = File(coversDir, "$safeId.webp.tmp")
        val finalFile = File(coversDir, "$safeId.webp")

        try {
            coverDownloadSemaphore.withPermit {
                getLocalCoverFile(cleanId)?.let { return@withPermit it }

                var downloaded = false
                if (!coverUrl.isNullOrBlank() && (coverUrl.startsWith("http://") || coverUrl.startsWith("https://"))) {
                    try {
                        val request = Request.Builder().url(coverUrl).build()
                        okHttpClient.newCall(request).execute().use { response ->
                            if (response.isSuccessful) {
                                response.body?.byteStream()?.use { input ->
                                    FileOutputStream(rawTemp).use { output ->
                                        input.copyTo(output)
                                    }
                                }
                                downloaded = rawTemp.exists() && rawTemp.length() > 0L
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                if (!downloaded) {
                    val cleanStoragePath = coverPath?.trim()?.trimStart('/')
                    val storageRef = when {
                        !cleanStoragePath.isNullOrBlank() -> storage.reference.child(cleanStoragePath)
                        !coverUrl.isNullOrBlank() && coverUrl.contains("firebasestorage.googleapis.com") -> {
                            runCatching { storage.getReferenceFromUrl(coverUrl) }.getOrNull()
                        }
                        else -> null
                    }
                    if (storageRef != null) {
                        runCatching {
                            storageRef.getFile(rawTemp).await()
                            downloaded = rawTemp.exists() && rawTemp.length() > 0L
                        }
                    }
                }

                if (!downloaded || !rawTemp.exists() || rawTemp.length() == 0L) {
                    return@withPermit null
                }

                val saved = compressImageToWebp(rawTemp, webpTemp, finalFile)
                if (saved && finalFile.exists() && finalFile.length() > 0L) {
                    val localAbsPath = finalFile.absolutePath
                    audiobookRepository?.updateBookCoverPath(cleanId, localAbsPath)
                    val currentList = _cachedBooks.value
                    if (currentList.any { it.id == cleanId && it.localCoverPath != localAbsPath }) {
                        val updated = currentList.map { b ->
                            if (b.id == cleanId) b.copy(localCoverPath = localAbsPath) else b
                        }
                        _cachedBooks.value = updated
                        saveCatalogToDisk(updated)
                    }
                    finalFile
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            runCatching { if (rawTemp.exists()) rawTemp.delete() }
            runCatching { if (webpTemp.exists()) webpTemp.delete() }
            inFlightCoverDownloads.remove(cleanId)
        }
    }

    private fun compressImageToWebp(rawFile: File, webpTemp: File, finalFile: File): Boolean {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(rawFile.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

            var sampleSize = 1
            while (bounds.outWidth / (sampleSize * 2) >= MAX_COVER_WIDTH_PX) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val decoded = BitmapFactory.decodeFile(rawFile.absolutePath, decodeOpts) ?: return false

            val bitmapToSave = if (decoded.width > MAX_COVER_WIDTH_PX) {
                val targetHeight = (decoded.height * (MAX_COVER_WIDTH_PX.toFloat() / decoded.width))
                    .toInt()
                    .coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(decoded, MAX_COVER_WIDTH_PX, targetHeight, true)
                if (scaled !== decoded) decoded.recycle()
                scaled
            } else {
                decoded
            }

            try {
                FileOutputStream(webpTemp).use { out ->
                    val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        Bitmap.CompressFormat.WEBP_LOSSY
                    } else {
                        @Suppress("DEPRECATION")
                        Bitmap.CompressFormat.WEBP
                    }
                    bitmapToSave.compress(format, COVER_WEBP_QUALITY, out)
                    out.flush()
                }
            } finally {
                bitmapToSave.recycle()
            }

            if (webpTemp.exists() && webpTemp.length() > 0L) {
                if (finalFile.exists()) finalFile.delete()
                if (!webpTemp.renameTo(finalFile)) {
                    webpTemp.copyTo(finalFile, overwrite = true)
                    webpTemp.delete()
                }
                true
            } else {
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Background-caches only missing book covers (max 3 concurrent) so covers stay 100% offline.
     */
    fun prefetchMissingCovers(books: List<RemoteBook>) {
        val missing = books.filter { b ->
            getLocalCoverFile(b.id) == null && (!b.coverUrl.isNullOrBlank() || !b.coverPath.isNullOrBlank())
        }
        if (missing.isEmpty()) return

        backgroundScope.launch {
            for (book in missing) {
                launch {
                    ensureCoverSavedLocally(book.id, book.coverUrl, book.coverPath)
                }
            }
        }
    }

    private val catalogWriteLock = Any()

    init {
        // Load persisted disk catalog on IO thread so Application.onCreate() stays fast and jank-free
        backgroundScope.launch {
            try {
                val initialDiskBooks = loadCatalogFromDisk()
                if (initialDiskBooks.isNotEmpty() && _cachedBooks.value.isEmpty()) {
                    _cachedBooks.value = initialDiskBooks
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    suspend fun syncBooksForUser(
        userStatus: String,
        forceRefresh: Boolean = false
    ): List<RemoteBook> = withContext(Dispatchers.IO) {
        try {
            // Fast Local-First Gate: if catalog was synced within the last 24h, skip Firestore completely!
            if (!forceRefresh && isBooksCatalogFresh()) {
                val diskOrMem = _cachedBooks.value.ifEmpty { loadCatalogFromDisk() }
                if (diskOrMem.isNotEmpty()) {
                    val enriched = attachLocalPaths(diskOrMem)
                    _cachedBooks.value = enriched
                    prefetchMissingCovers(enriched)
                    _syncState.value = SyncProgressState.Completed(enriched, isFromCacheOnly = true)
                    return@withContext enriched
                }
            }

            // 1. Fetch remote book records from Firestore
            val snapshot = firestore.collection("books").get().await()
            val remoteList = mutableListOf<RemoteBook>()

            for (doc in snapshot.documents) {
                val rawPdfUrl = doc.getString("pdfUrl")
                val rawPdfDriveUrl = doc.getString("pdfDriveUrl")
                val effectivePdfUrl = rawPdfUrl?.takeIf { it.isNotBlank() } ?: rawPdfDriveUrl?.takeIf { it.isNotBlank() }

                val book = RemoteBook(
                    id = doc.id,
                    title = doc.getString("title") ?: "Untitled",
                    subtitle = doc.getString("subtitle"),
                    author = doc.getString("author"),
                    translator = doc.getString("translator"),
                    tagline = doc.getString("tagline"),
                    category = doc.getString("category") ?: "General",
                    language = doc.getString("language") ?: "Bangla",
                    audioUrl = doc.getString("audioUrl"),
                    summaryMdUrl = doc.getString("summaryMdUrl"),
                    summaryMdPath = doc.getString("summaryMdPath"),
                    summaryFilename = doc.getString("summaryFilename"),
                    fullBookMdUrl = doc.getString("fullBookMdUrl"),
                    fullBookMdPath = doc.getString("fullBookMdPath"),
                    fullBookFilename = doc.getString("fullBookFilename"),
                    pdfUrl = effectivePdfUrl,
                    pdfDriveUrl = rawPdfDriveUrl,
                    pdfPath = doc.getString("pdfPath"),
                    pdfFilename = doc.getString("pdfFilename"),
                    coverUrl = doc.getString("coverUrl"),
                    coverPath = doc.getString("coverPath"),
                    summarySnippet = doc.getString("summarySnippet"),
                    totalWords = doc.getLong("totalWords")?.toInt() ?: 0,
                    estimatedMinutes = doc.getLong("estimatedMinutes")?.toInt() ?: 1,
                    hasSummary = doc.getBoolean("hasSummary") ?: (!doc.getString("summaryMdUrl").isNullOrBlank() || !doc.getString("summaryMdPath").isNullOrBlank()),
                    hasFullBook = doc.getBoolean("hasFullBook") ?: (!doc.getString("fullBookMdUrl").isNullOrBlank() || !doc.getString("fullBookMdPath").isNullOrBlank()),
                    hasPdf = doc.getBoolean("hasPdf") ?: (!effectivePdfUrl.isNullOrBlank() || !doc.getString("pdfPath").isNullOrBlank()),
                    slug = doc.getString("slug"),
                    publishedAtIso = doc.getString("publishedAtIso")
                )

                // Include all books from Firestore so the library displays the entire catalog
                remoteList.add(book)
            }

            // 2. Link existing permanent local files (covers, summary/full .md)
            val enrichedList = attachLocalPaths(remoteList)

            // 3. Index books into Room using local cover path when available
            for (book in enrichedList) {
                val summaryPath = book.localSummaryPath
                val fullPath = book.localFullBookPath
                var primaryImported = false

                // 1. If summary markdown exists, import it as primary book (book.id)
                if (!summaryPath.isNullOrBlank()) {
                    val file = File(summaryPath)
                    if (file.exists() && file.length() > 0) {
                        audiobookRepository?.importDownloadedBook(
                            file = file,
                            bookId = book.id,
                            title = book.title,
                            author = book.author,
                            coverPath = book.localCoverPath ?: book.coverUrl
                        )
                        primaryImported = true
                    }
                }

                // 2. If no summary, but full markdown exists, import full book as primary book (book.id)
                if (!primaryImported && !fullPath.isNullOrBlank()) {
                    val file = File(fullPath)
                    if (file.exists() && file.length() > 0) {
                        audiobookRepository?.importDownloadedBook(
                            file = file,
                            bookId = book.id,
                            title = book.title,
                            author = book.author,
                            coverPath = book.localCoverPath ?: book.coverUrl
                        )
                        primaryImported = true
                    }
                }

                // 3. Always import full book under "${book.id}_full" if full file exists
                if (!fullPath.isNullOrBlank()) {
                    val fullFile = File(fullPath)
                    if (fullFile.exists() && fullFile.length() > 0) {
                        audiobookRepository?.importDownloadedBook(
                            file = fullFile,
                            bookId = "${book.id}_full",
                            title = "${book.title} (সম্পূর্ণ)",
                            author = book.author,
                            coverPath = book.localCoverPath ?: book.coverUrl
                        )
                    }
                }

                // 4. If neither markdown file is downloaded yet, ensure placeholder entry in Room
                if (!primaryImported) {
                    audiobookRepository?.ensureBookPlaceholder(
                        bookId = book.id,
                        title = book.title,
                        author = book.author,
                        coverPath = book.localCoverPath ?: book.coverUrl,
                        description = book.subtitle ?: book.tagline
                    )
                }
            }

            _cachedBooks.value = enrichedList
            // Persist full catalog to local disk and mark sync timestamp for 24h TTL
            saveCatalogToDisk(enrichedList)
            appPreferences?.setLastBooksCatalogSyncTime()
            // Download & compress missing cover images ONCE in background for permanent offline use
            prefetchMissingCovers(enrichedList)
            _syncState.value = SyncProgressState.Completed(enrichedList, isFromCacheOnly = false)
            enrichedList
        } catch (e: Exception) {
            e.printStackTrace()
            // On error / offline: build list from local disk
            val offlineList = loadOfflineCachedBooks(userStatus)
            _cachedBooks.value = offlineList
            _syncState.value = SyncProgressState.Completed(offlineList, isFromCacheOnly = true)
            offlineList
        }
    }

    private fun downloadFile(url: String, destination: File) {
        try {
            val request = Request.Builder().url(url).build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return
                response.body?.byteStream()?.use { input ->
                    FileOutputStream(destination).use { output ->
                        input.copyTo(output)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun convertDriveUrlToDirectDownload(url: String): String {
        if (!url.contains("drive.google.com")) return url
        val fileId = when {
            url.contains("/file/d/") -> {
                url.substringAfter("/file/d/").substringBefore("/").substringBefore("?")
            }
            url.contains("id=") -> {
                url.substringAfter("id=").substringBefore("&")
            }
            else -> null
        }
        return if (!fileId.isNullOrBlank()) {
            "https://drive.google.com/uc?export=download&id=$fileId"
        } else {
            url
        }
    }

    suspend fun downloadMarkdownFile(
        url: String?,
        storagePath: String?,
        destination: File
    ): Boolean = withContext(Dispatchers.IO) {
        val tempFile = File(destination.parentFile ?: booksDir, "${destination.name}.tmp")
        try {
            destination.parentFile?.mkdirs()
            if (tempFile.exists()) tempFile.delete()

            if (!url.isNullOrBlank()) {
                val effectiveUrl = convertDriveUrlToDirectDownload(url)
                val request = Request.Builder().url(effectiveUrl).build()
                okHttpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        response.body?.byteStream()?.use { input ->
                            FileOutputStream(tempFile).use { output ->
                                input.copyTo(output)
                                output.flush()
                            }
                        }
                    }
                }
            }

            if (tempFile.exists() && tempFile.length() > 0L) {
                if (destination.exists()) destination.delete()
                if (!tempFile.renameTo(destination)) {
                    tempFile.copyTo(destination, overwrite = true)
                    tempFile.delete()
                }
                return@withContext destination.exists() && destination.length() > 0L
            }

            val cleanStoragePath = storagePath?.trim()?.trimStart('/')
            val storageRef = when {
                !cleanStoragePath.isNullOrBlank() -> storage.reference.child(cleanStoragePath)
                !url.isNullOrBlank() && url.contains("firebasestorage.googleapis.com") -> {
                    try { storage.getReferenceFromUrl(url) } catch (e: Exception) { null }
                }
                else -> null
            }

            if (storageRef != null) {
                storageRef.getFile(tempFile).await()
                if (tempFile.exists() && tempFile.length() > 0L) {
                    if (destination.exists()) destination.delete()
                    if (!tempFile.renameTo(destination)) {
                        tempFile.copyTo(destination, overwrite = true)
                        tempFile.delete()
                    }
                    return@withContext destination.exists() && destination.length() > 0L
                }
            }

            false
        } catch (e: Exception) {
            e.printStackTrace()
            false
        } finally {
            runCatching { if (tempFile.exists()) tempFile.delete() }
        }
    }

    /**
     * Downloads a single book's markdown (summary or full) on-demand when the user opens or plays it,
     * saves it permanently in local storage, and indexes it into Room so Firebase is never queried again.
     */
    suspend fun ensureBookDownloadedOnDemand(
        bookId: String,
        isFull: Boolean = false
    ): File? = withContext(Dispatchers.IO) {
        val cleanBookId = if (isFull) bookId.removeSuffix("_full") else bookId
        val targetFileName = if (isFull) "${cleanBookId}_full.md" else "${cleanBookId}_summary.md"
        val targetFile = File(booksDir, targetFileName)

        if (targetFile.exists() && targetFile.length() > 0) {
            val importBookId = if (isFull) "${cleanBookId}_full" else cleanBookId
            ensureFileImportedIntoRoom(targetFile, importBookId, cleanBookId, isFull)
            return@withContext targetFile
        }
        val altFile = if (isFull) File(booksDir, "${cleanBookId}_summary.md") else File(booksDir, "${cleanBookId}_full.md")
        if (altFile.exists() && altFile.length() > 0) {
            val importBookId = if (isFull) "${cleanBookId}_full" else cleanBookId
            ensureFileImportedIntoRoom(altFile, importBookId, cleanBookId, isFull)
            return@withContext altFile
        }

        var book = cachedBooks.value.find { it.id == cleanBookId || it.slug == cleanBookId }
        if (book == null) {
            try {
                val doc = withTimeoutOrNull(1500L) {
                    firestore.collection("books").document(cleanBookId).get().await()
                }
                if (doc != null && doc.exists()) {
                    val rawPdfUrl = doc.getString("pdfUrl")
                    val rawPdfDriveUrl = doc.getString("pdfDriveUrl")
                    val effectivePdfUrl = rawPdfUrl?.takeIf { it.isNotBlank() } ?: rawPdfDriveUrl?.takeIf { it.isNotBlank() }

                    book = RemoteBook(
                        id = doc.id,
                        title = doc.getString("title") ?: "বই",
                        subtitle = doc.getString("subtitle"),
                        author = doc.getString("author"),
                        category = doc.getString("category") ?: "সাধারণ",
                        summaryMdUrl = doc.getString("summaryMdUrl"),
                        summaryMdPath = doc.getString("summaryMdPath"),
                        fullBookMdUrl = doc.getString("fullBookMdUrl"),
                        fullBookMdPath = doc.getString("fullBookMdPath"),
                        pdfUrl = effectivePdfUrl,
                        pdfDriveUrl = rawPdfDriveUrl,
                        coverUrl = doc.getString("coverUrl"),
                        coverPath = doc.getString("coverPath"),
                        localCoverPath = getLocalCoverFile(doc.id)?.absolutePath
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        val hasSummary = !book?.summaryMdUrl.isNullOrBlank() || !book?.summaryMdPath.isNullOrBlank()
        val mdUrl = if (isFull || !hasSummary) (book?.fullBookMdUrl ?: book?.summaryMdUrl) else (book?.summaryMdUrl ?: book?.fullBookMdUrl)
        val mdPath = if (isFull || !hasSummary) (book?.fullBookMdPath ?: book?.summaryMdPath) else (book?.summaryMdPath ?: book?.fullBookMdPath)

        if (mdUrl.isNullOrBlank() && mdPath.isNullOrBlank()) {
            return@withContext null
        }

        val effectiveDestination = if (!hasSummary && !isFull) File(booksDir, "${cleanBookId}_full.md") else targetFile
        val downloaded = downloadMarkdownFile(mdUrl, mdPath, effectiveDestination)
        if (downloaded && effectiveDestination.exists() && effectiveDestination.length() > 0) {
            val localCover = getLocalCoverFile(cleanBookId)
                ?: book?.let { ensureCoverSavedLocally(cleanBookId, it.coverUrl, it.coverPath) }
            val effectiveCover = localCover?.absolutePath ?: book?.localCoverPath ?: book?.coverUrl

            val importBookId = if (isFull) "${cleanBookId}_full" else cleanBookId
            val title = if (isFull) "${book?.title ?: "বই"} (সম্পূর্ণ)" else (book?.title ?: "বই")
            audiobookRepository?.importDownloadedBook(
                file = effectiveDestination,
                bookId = importBookId,
                title = title,
                author = book?.author,
                coverPath = effectiveCover
            )
            // If there's no summary, also register cleanBookId so both normal and full routes find the book
            if (!hasSummary && isFull) {
                audiobookRepository?.importDownloadedBook(
                    file = effectiveDestination,
                    bookId = cleanBookId,
                    title = book?.title ?: "বই",
                    author = book?.author,
                    coverPath = effectiveCover
                )
            }
            // Update in-memory + disk catalog so offline badges & paths stay accurate
            val currentList = _cachedBooks.value
            if (currentList.isNotEmpty()) {
                val updated = attachLocalPaths(currentList)
                _cachedBooks.value = updated
                saveCatalogToDisk(updated)
            }
            return@withContext effectiveDestination
        }
        null
    }

    private suspend fun ensureFileImportedIntoRoom(
        file: File,
        importBookId: String,
        cleanBookId: String,
        isFull: Boolean
    ) {
        val repo = audiobookRepository ?: return
        val existingChapters = repo.getChaptersForBookSync(importBookId)
        val existingBook = repo.getBookById(importBookId)
        if (existingBook == null || existingChapters.isEmpty() || existingBook.filePath.isBlank()) {
            val cached = _cachedBooks.value.find { it.id == cleanBookId || it.slug == cleanBookId }
            val title = if (isFull) {
                "${cached?.title ?: cleanBookId} (সম্পূর্ণ)"
            } else {
                cached?.title ?: cleanBookId
            }
            repo.importDownloadedBook(
                file = file,
                bookId = importBookId,
                title = title,
                author = cached?.author,
                coverPath = cached?.localCoverPath ?: cached?.coverUrl
            )
            if (isFull && repo.getBookById(cleanBookId) == null) {
                repo.importDownloadedBook(
                    file = file,
                    bookId = cleanBookId,
                    title = cached?.title ?: cleanBookId,
                    author = cached?.author,
                    coverPath = cached?.localCoverPath ?: cached?.coverUrl
                )
            }
        }
    }

    fun getPdfLocalFile(bookId: String): File {
        return File(booksDir, "$bookId.pdf")
    }

    suspend fun downloadPdfManually(
        bookId: String,
        providedPdfUrl: String? = null,
        providedPdfPath: String? = null,
        bookTitle: String? = null,
        onProgress: (Int) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val destination = getPdfLocalFile(bookId)
            destination.parentFile?.mkdirs()

            var effectivePdfUrl = providedPdfUrl
            var effectivePdfPath = providedPdfPath

            // If neither URL nor Path is known, check in cached books
            if (effectivePdfUrl.isNullOrBlank() && effectivePdfPath.isNullOrBlank()) {
                val cached = _cachedBooks.value.find {
                    it.id == bookId ||
                    it.slug == bookId ||
                    (!bookTitle.isNullOrBlank() && it.title.equals(bookTitle, ignoreCase = true))
                }
                if (cached != null) {
                    effectivePdfUrl = cached.pdfUrl
                    effectivePdfPath = cached.pdfPath
                }
            }

            // If still missing, query Firestore directly
            if (effectivePdfUrl.isNullOrBlank() && effectivePdfPath.isNullOrBlank()) {
                try {
                    val doc = firestore.collection("books").document(bookId).get().await()
                    if (doc.exists()) {
                        effectivePdfUrl = doc.getString("pdfUrl")
                        effectivePdfPath = doc.getString("pdfPath")
                    } else {
                        val bySlug = firestore.collection("books").whereEqualTo("slug", bookId).get().await()
                        val slugDoc = bySlug.documents.firstOrNull()
                        if (slugDoc != null) {
                            effectivePdfUrl = slugDoc.getString("pdfUrl")
                            effectivePdfPath = slugDoc.getString("pdfPath")
                        } else if (!bookTitle.isNullOrBlank()) {
                            val byTitle = firestore.collection("books").whereEqualTo("title", bookTitle).get().await()
                            val titleDoc = byTitle.documents.firstOrNull()
                            if (titleDoc != null) {
                                effectivePdfUrl = titleDoc.getString("pdfUrl")
                                effectivePdfPath = titleDoc.getString("pdfPath")
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            // If still missing, but destination file already exists and is non-empty, use it
            if (effectivePdfUrl.isNullOrBlank() && effectivePdfPath.isNullOrBlank()) {
                if (destination.exists() && destination.length() > 0) {
                    return@withContext Result.success(destination)
                }
                return@withContext Result.failure(Exception("এই বইয়ের কোনো পিডিএফ লিঙ্ক বা ফাইল ক্লাউডে পাওয়া যায়নি।"))
            }

            var downloadSuccess = false
            var lastError: Exception? = null

            // 1. Try downloading via HTTP if valid url
            if (!effectivePdfUrl.isNullOrBlank() && (effectivePdfUrl.startsWith("http://") || effectivePdfUrl.startsWith("https://"))) {
                try {
                    val request = Request.Builder().url(effectivePdfUrl).build()
                    val response = okHttpClient.newCall(request).execute()

                    if (response.isSuccessful) {
                        val body = response.body
                        if (body != null) {
                            val contentLength = body.contentLength()
                            body.byteStream().use { input ->
                                FileOutputStream(destination).use { output ->
                                    val buffer = ByteArray(8 * 1024)
                                    var bytesRead: Int
                                    var totalRead = 0L

                                    while (input.read(buffer).also { bytesRead = it } != -1) {
                                        output.write(buffer, 0, bytesRead)
                                        totalRead += bytesRead
                                        if (contentLength > 0) {
                                            val progress = ((totalRead * 100) / contentLength).toInt()
                                            onProgress(progress.coerceIn(0, 100))
                                        }
                                    }
                                    output.flush()
                                }
                            }
                            if (destination.exists() && destination.length() > 0) {
                                downloadSuccess = true
                            }
                        }
                    } else {
                        lastError = Exception("HTTP Error: ${response.code}")
                    }
                } catch (e: Exception) {
                    lastError = e
                }
            }

            // 2. If OkHttp download didn't succeed, try Firebase Storage SDK directly
            if (!downloadSuccess) {
                try {
                    val storageRef = when {
                        !effectivePdfPath.isNullOrBlank() -> storage.reference.child(effectivePdfPath)
                        !effectivePdfUrl.isNullOrBlank() && effectivePdfUrl.contains("firebasestorage.googleapis.com") -> {
                            storage.getReferenceFromUrl(effectivePdfUrl)
                        }
                        else -> null
                    }

                    if (storageRef != null) {
                        val task = storageRef.getFile(destination)
                        task.addOnProgressListener { snapshot ->
                            if (snapshot.totalByteCount > 0) {
                                val progress = ((snapshot.bytesTransferred * 100) / snapshot.totalByteCount).toInt()
                                onProgress(progress.coerceIn(0, 100))
                            }
                        }.await()

                        if (destination.exists() && destination.length() > 0) {
                            downloadSuccess = true
                        }
                    }
                } catch (storageEx: Exception) {
                    storageEx.printStackTrace()
                    lastError = storageEx
                }
            }

            if (downloadSuccess) {
                val book = _cachedBooks.value.find { it.id == bookId }
                if (book != null) {
                    book.localPdfPath = destination.absolutePath
                }
                Result.success(destination)
            } else {
                Result.failure(lastError ?: Exception("পিডিএফ ডাউনলোড সম্পন্ন হয়নি"))
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    private suspend fun loadOfflineCachedBooks(userStatus: String): List<RemoteBook> {
        val diskCatalog = loadCatalogFromDisk()
        if (diskCatalog.isNotEmpty()) {
            for (book in diskCatalog) {
                val summaryFile = File(booksDir, "${book.id}_summary.md").takeIf { it.exists() && it.length() > 0 }
                val fullBookFile = File(booksDir, "${book.id}_full.md").takeIf { it.exists() && it.length() > 0 }
                val primaryFile = summaryFile ?: fullBookFile
                if (primaryFile != null) {
                    audiobookRepository?.importDownloadedBook(
                        file = primaryFile,
                        bookId = book.id,
                        title = book.title,
                        author = book.author,
                        coverPath = book.localCoverPath ?: book.coverUrl
                    )
                }
                if (fullBookFile != null) {
                    audiobookRepository?.importDownloadedBook(
                        file = fullBookFile,
                        bookId = "${book.id}_full",
                        title = "${book.title} (সম্পূর্ণ)",
                        author = book.author,
                        coverPath = book.localCoverPath ?: book.coverUrl
                    )
                }
            }
            return diskCatalog
        }

        val allFiles = booksDir.listFiles() ?: return emptyList()
        val bookIds = allFiles
            .map { it.name }
            .filter { it.endsWith("_summary.md") || it.endsWith("_full.md") || it.endsWith(".pdf") }
            .map {
                it.removeSuffix("_summary.md")
                    .removeSuffix("_full.md")
                    .removeSuffix(".pdf")
            }
            .distinct()

        return bookIds.map { bookId ->
            val summaryFile = File(booksDir, "${bookId}_summary.md").takeIf { it.exists() && it.length() > 0 }
            val fullBookFile = File(booksDir, "${bookId}_full.md").takeIf { it.exists() && it.length() > 0 }
            val pdfFile = File(booksDir, "${bookId}.pdf").takeIf { it.exists() && it.length() > 0 }
            val cover = getLocalCoverFile(bookId)

            val titleGuess = if (bookId == "hasir_golpo_50") "হাসির গল্প সংকলন" else bookId.replace("_", " ")
            val authorGuess = if (bookId == "hasir_golpo_50") "নির্বাচিত লোকজ ও ধ্রুপদী সাহিত্য" else null
            val categoryGuess = if (bookId == "hasir_golpo_50") "হাসির গল্প ও নির্মল বিনোদন" else "আত্মউন্নয়ন"

            if (summaryFile != null) {
                audiobookRepository?.importDownloadedBook(
                    file = summaryFile,
                    bookId = bookId,
                    title = titleGuess,
                    author = authorGuess,
                    coverPath = cover?.absolutePath
                )
            } else if (fullBookFile != null) {
                audiobookRepository?.importDownloadedBook(
                    file = fullBookFile,
                    bookId = bookId,
                    title = titleGuess,
                    author = authorGuess,
                    coverPath = cover?.absolutePath
                )
            }

            if (fullBookFile != null) {
                audiobookRepository?.importDownloadedBook(
                    file = fullBookFile,
                    bookId = "${bookId}_full",
                    title = "$titleGuess (সম্পূর্ণ)",
                    author = authorGuess,
                    coverPath = cover?.absolutePath
                )
            }

            val contentSnippet = try {
                (summaryFile ?: fullBookFile)?.bufferedReader()?.use { it.readLines().take(5).joinToString(" ") } ?: ""
            } catch (e: Exception) { "" }

            RemoteBook(
                id = bookId,
                title = titleGuess,
                author = authorGuess,
                category = categoryGuess,
                summarySnippet = contentSnippet,
                localSummaryPath = summaryFile?.absolutePath,
                localFullBookPath = fullBookFile?.absolutePath,
                localPdfPath = pdfFile?.absolutePath,
                localCoverPath = cover?.absolutePath,
                hasSummary = summaryFile != null,
                hasFullBook = fullBookFile != null,
                hasPdf = pdfFile != null
            )
        }
    }

    fun saveCatalogToDisk(books: List<RemoteBook>) {
        if (books.isEmpty()) return
        synchronized(catalogWriteLock) {
            try {
                val jsonArray = JSONArray()
                for (b in books) {
                    val obj = JSONObject()
                    obj.put("id", b.id)
                    obj.put("title", b.title)
                    obj.put("subtitle", b.subtitle ?: "")
                    obj.put("author", b.author ?: "")
                    obj.put("translator", b.translator ?: "")
                    obj.put("tagline", b.tagline ?: "")
                    obj.put("category", b.category ?: "সাধারণ")
                    obj.put("language", b.language ?: "Bangla")
                    obj.put("audioUrl", b.audioUrl ?: "")
                    obj.put("summaryMdUrl", b.summaryMdUrl ?: "")
                    obj.put("summaryMdPath", b.summaryMdPath ?: "")
                    obj.put("summaryFilename", b.summaryFilename ?: "")
                    obj.put("fullBookMdUrl", b.fullBookMdUrl ?: "")
                    obj.put("fullBookMdPath", b.fullBookMdPath ?: "")
                    obj.put("fullBookFilename", b.fullBookFilename ?: "")
                    obj.put("pdfUrl", b.pdfUrl ?: "")
                    obj.put("pdfDriveUrl", b.pdfDriveUrl ?: "")
                    obj.put("pdfPath", b.pdfPath ?: "")
                    obj.put("pdfFilename", b.pdfFilename ?: "")
                    obj.put("coverUrl", b.coverUrl ?: "")
                    obj.put("coverPath", b.coverPath ?: "")
                    obj.put("summarySnippet", b.summarySnippet ?: "")
                    obj.put("totalWords", b.totalWords)
                    obj.put("estimatedMinutes", b.estimatedMinutes)
                    obj.put("hasSummary", b.hasSummary)
                    obj.put("hasFullBook", b.hasFullBook)
                    obj.put("hasPdf", b.hasPdf)
                    obj.put("slug", b.slug ?: "")
                    obj.put("publishedAtIso", b.publishedAtIso ?: "")
                    jsonArray.put(obj)
                }
                val tmpFile = File(catalogFile.parentFile, "${catalogFile.name}.tmp")
                tmpFile.writeText(jsonArray.toString())
                if (!tmpFile.renameTo(catalogFile)) {
                    tmpFile.copyTo(catalogFile, overwrite = true)
                    tmpFile.delete()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun loadCatalogFromDisk(): List<RemoteBook> {
        if (!catalogFile.exists() || catalogFile.length() == 0L) return emptyList()
        return try {
            val jsonString = catalogFile.readText()
            val jsonArray = JSONArray(jsonString)
            val list = mutableListOf<RemoteBook>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val id = obj.optString("id")
                if (id.isBlank()) continue

                val summaryLocal = File(booksDir, "${id}_summary.md").takeIf { it.exists() && it.length() > 0 }
                val fullLocal = File(booksDir, "${id}_full.md").takeIf { it.exists() && it.length() > 0 }
                val pdfLocal = File(booksDir, "$id.pdf").takeIf { it.exists() && it.length() > 0 }
                val coverLocal = getLocalCoverFile(id)

                val book = RemoteBook(
                    id = id,
                    title = obj.optString("title", "বই"),
                    subtitle = obj.optString("subtitle").takeIf { it.isNotBlank() },
                    author = obj.optString("author").takeIf { it.isNotBlank() },
                    translator = obj.optString("translator").takeIf { it.isNotBlank() },
                    tagline = obj.optString("tagline").takeIf { it.isNotBlank() },
                    category = obj.optString("category", "সাধারণ").takeIf { it.isNotBlank() } ?: "সাধারণ",
                    language = obj.optString("language", "Bangla"),
                    audioUrl = obj.optString("audioUrl").takeIf { it.isNotBlank() },
                    summaryMdUrl = obj.optString("summaryMdUrl").takeIf { it.isNotBlank() },
                    summaryMdPath = obj.optString("summaryMdPath").takeIf { it.isNotBlank() },
                    summaryFilename = obj.optString("summaryFilename").takeIf { it.isNotBlank() },
                    fullBookMdUrl = obj.optString("fullBookMdUrl").takeIf { it.isNotBlank() },
                    fullBookMdPath = obj.optString("fullBookMdPath").takeIf { it.isNotBlank() },
                    fullBookFilename = obj.optString("fullBookFilename").takeIf { it.isNotBlank() },
                    pdfUrl = obj.optString("pdfUrl").takeIf { it.isNotBlank() },
                    pdfDriveUrl = obj.optString("pdfDriveUrl").takeIf { it.isNotBlank() },
                    pdfPath = obj.optString("pdfPath").takeIf { it.isNotBlank() },
                    pdfFilename = obj.optString("pdfFilename").takeIf { it.isNotBlank() },
                    coverUrl = obj.optString("coverUrl").takeIf { it.isNotBlank() },
                    coverPath = obj.optString("coverPath").takeIf { it.isNotBlank() },
                    summarySnippet = obj.optString("summarySnippet").takeIf { it.isNotBlank() },
                    totalWords = obj.optInt("totalWords", 0),
                    estimatedMinutes = obj.optInt("estimatedMinutes", 1),
                    hasSummary = obj.optBoolean("hasSummary", false),
                    hasFullBook = obj.optBoolean("hasFullBook", false),
                    hasPdf = obj.optBoolean("hasPdf", false),
                    slug = obj.optString("slug").takeIf { it.isNotBlank() },
                    publishedAtIso = obj.optString("publishedAtIso").takeIf { it.isNotBlank() },
                    localSummaryPath = summaryLocal?.absolutePath,
                    localFullBookPath = fullLocal?.absolutePath,
                    localPdfPath = pdfLocal?.absolutePath,
                    localCoverPath = coverLocal?.absolutePath
                )
                list.add(book)
            }
            list
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun getOfflineStorageStats(): OfflineStorageStats = withContext(Dispatchers.IO) {
        var coversBytes = 0L
        var coversCount = 0
        var markdownBytes = 0L
        var markdownCount = 0

        coversDir.listFiles()?.forEach { f ->
            if (f.isFile && !f.name.endsWith(".tmp")) {
                coversBytes += f.length()
                coversCount++
            }
        }
        booksDir.listFiles()?.forEach { f ->
            if (f.isFile && !f.name.endsWith(".tmp")) {
                when {
                    f.name.endsWith("_cover.jpg") || f.name.endsWith("_cover.png") -> {
                        coversBytes += f.length()
                        coversCount++
                    }
                    f.name.endsWith(".md") -> {
                        markdownBytes += f.length()
                        markdownCount++
                    }
                }
            }
        }

        val coilCacheDir = File(context.filesDir, "coil_image_cache")
        val imageCacheBytes = computeDirectoryBytes(coilCacheDir)
        val lastSync = maxOf(
            appPreferences?.getLastBooksCatalogSyncTime() ?: 0L,
            appPreferences?.getLastHomeCatalogSyncTime() ?: 0L
        )

        OfflineStorageStats(
            coversBytes = coversBytes,
            coversCount = coversCount,
            markdownBytes = markdownBytes,
            markdownCount = markdownCount,
            imageCacheBytes = imageCacheBytes,
            totalBytes = coversBytes + markdownBytes + imageCacheBytes,
            lastSyncTimeMs = lastSync
        )
    }

    private fun computeDirectoryBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        var sum = 0L
        dir.walkTopDown().forEach { f ->
            if (f.isFile) sum += f.length()
        }
        return sum
    }

    suspend fun clearOfflineCache(
        clearCovers: Boolean = true,
        clearMarkdown: Boolean = true,
        clearImageCache: Boolean = true
    ): OfflineStorageStats = withContext(Dispatchers.IO) {
        if (clearCovers) {
            coversDir.listFiles()?.forEach { runCatching { it.delete() } }
            booksDir.listFiles()?.forEach { f ->
                if (f.isFile && (f.name.endsWith("_cover.jpg") || f.name.endsWith("_cover.png"))) {
                    runCatching { f.delete() }
                }
            }
        }
        if (clearMarkdown) {
            booksDir.listFiles()?.forEach { f ->
                if (f.isFile && f.name.endsWith(".md")) {
                    runCatching { f.delete() }
                }
            }
        }
        if (clearImageCache) {
            File(context.filesDir, "coil_image_cache").listFiles()?.forEach {
                runCatching { it.deleteRecursively() }
            }
        }
        if (clearCovers && clearMarkdown) {
            homeCatalogCache.clearAll()
            appPreferences?.clearCatalogSyncTimestamps()
        }
        // Re-sync local path metadata on cachedBooks
        if (_cachedBooks.value.isNotEmpty()) {
            val refreshed = _cachedBooks.value.map { b ->
                val coverLocal = getLocalCoverFile(b.id)
                val summaryLocal = File(booksDir, "${b.id}_summary.md").takeIf { it.exists() && it.length() > 0L }
                val fullLocal = File(booksDir, "${b.id}_full.md").takeIf { it.exists() && it.length() > 0L }
                b.copy(
                    localCoverPath = coverLocal?.absolutePath,
                    localSummaryPath = summaryLocal?.absolutePath,
                    localFullBookPath = fullLocal?.absolutePath
                )
            }
            _cachedBooks.value = refreshed
            saveCatalogToDisk(refreshed)
        }
        getOfflineStorageStats()
    }
}

