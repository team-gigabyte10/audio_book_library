package com.gigabyte.bookstore.presentation.bookdetails

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gigabyte.bookstore.BanglaAudiobookApp
import com.gigabyte.bookstore.data.local.entities.PlaybackHistoryEntity
import com.gigabyte.bookstore.data.models.Book
import com.gigabyte.bookstore.data.models.Chapter
import com.gigabyte.bookstore.data.models.PlaybackState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.gigabyte.bookstore.data.repository.BookSyncManager
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

class BookDetailsViewModel(
    application: Application,
    private val bookId: String
) : AndroidViewModel(application) {

    private val app = application as BanglaAudiobookApp
    private val repository = app.repository
    val player = app.player
    val appPreferences = app.appPreferences
    val syncManager = app.syncManager
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    val userStatus: StateFlow<String> = appPreferences.userStatus

    private val _book = MutableStateFlow<Book?>(null)
    val book: StateFlow<Book?> = _book.asStateFlow()

    private val _chapters = MutableStateFlow<List<Chapter>>(emptyList())
    val chapters: StateFlow<List<Chapter>> = _chapters.asStateFlow()

    private val _history = MutableStateFlow<PlaybackHistoryEntity?>(null)
    val history: StateFlow<PlaybackHistoryEntity?> = _history.asStateFlow()

    val playbackState: StateFlow<PlaybackState> = player.playbackState

    val bookmarkedBookIds: StateFlow<Set<String>> = appPreferences.bookmarkedBookIds
    val unlockedModuleUpdates: StateFlow<Long> = appPreferences.unlockedModuleUpdates
    val unlockedBundles: StateFlow<Set<String>> = appPreferences.unlockedBundles
    val rewardUnlockHours: StateFlow<Int> = appPreferences.bookRewardUnlockHours
    val allowBookRewardAdUnlock: StateFlow<Boolean> = appPreferences.allowBookRewardAdUnlock
    val bookUnlockMode: StateFlow<String> = appPreferences.bookUnlockMode
    val cachedBooks: StateFlow<List<com.gigabyte.bookstore.data.models.RemoteBook>> = syncManager.cachedBooks
    val categoryFreeBookIds: StateFlow<Set<String>> = syncManager.categoryFreeBookIds

    private fun normalizeCategory(raw: String?): String {
        val cat = raw?.trim()
        return if (cat.isNullOrBlank() || cat.equals("General", ignoreCase = true)) {
            "আত্মউন্নয়ন ও ক্লাসিক"
        } else {
            cat
        }
    }

    fun isCategoryFreeBook(): Boolean {
        val freeIds = syncManager.categoryFreeBookIds.value
        if (freeIds.contains(bookId)) return true
        val currentBookId = _book.value?.id
        if (!currentBookId.isNullOrBlank() && freeIds.contains(currentBookId)) return true

        val allBooks = syncManager.cachedBooks.value
        val thisBook = allBooks.find { it.id == bookId || it.slug == bookId } ?: return false
        if (freeIds.contains(thisBook.id) || (thisBook.slug != null && freeIds.contains(thisBook.slug))) return true

        val catName = normalizeCategory(thisBook.category)
        val booksInSameCategory = allBooks.filter {
            normalizeCategory(it.category).equals(catName, ignoreCase = true)
        }
        val freeCount = appPreferences.getFreeBooksPerCategoryCount().coerceAtLeast(1)
        val idx = booksInSameCategory.indexOfFirst { it.id == thisBook.id || it.slug == thisBook.slug }
        return idx != -1 && idx < freeCount
    }

    fun isBookUnlockedForReading(): Boolean = appPreferences.isBookUnlockedForReading(bookId, isCategoryFreeBook())
    fun isRewardAdUnlockAllowed(): Boolean = appPreferences.isBookRewardAdUnlockAllowed()
    fun isPdfUnlocked(): Boolean = appPreferences.isPdfUnlocked(bookId)
    fun getBookRemainingMillis(): Long = appPreferences.getBookRemainingMillis(bookId)
    fun unlockBookFor24Hours() = appPreferences.unlockBookFor24Hours(bookId)

    fun toggleBookmark(): Boolean {
        return appPreferences.toggleBookmark(bookId)
    }

    private val booksDir: File by lazy {
        File(application.filesDir, "book-store").apply { if (!exists()) mkdirs() }
    }

    private val _isPdfDownloaded = MutableStateFlow(false)
    val isPdfDownloaded: StateFlow<Boolean> = _isPdfDownloaded.asStateFlow()

    private val _isFullBookDownloaded = MutableStateFlow(false)
    val isFullBookDownloaded: StateFlow<Boolean> = _isFullBookDownloaded.asStateFlow()

    private val _isDownloadingFullBook = MutableStateFlow(false)
    val isDownloadingFullBook: StateFlow<Boolean> = _isDownloadingFullBook.asStateFlow()

    private val _pdfDownloadProgress = MutableStateFlow<Int?>(null)
    val pdfDownloadProgress: StateFlow<Int?> = _pdfDownloadProgress.asStateFlow()

    // We can also track the remote PDF URL & Path from Firestore or cached books
    private val _remotePdfUrl = MutableStateFlow<String?>(null)
    val remotePdfUrl: StateFlow<String?> = _remotePdfUrl.asStateFlow()

    private val _remotePdfPath = MutableStateFlow<String?>(null)
    val remotePdfPath: StateFlow<String?> = _remotePdfPath.asStateFlow()

    private val _downloadErrorMessage = MutableStateFlow<String?>(null)
    val downloadErrorMessage: StateFlow<String?> = _downloadErrorMessage.asStateFlow()

    private val _downloadSuccessMessage = MutableStateFlow<String?>(null)
    val downloadSuccessMessage: StateFlow<String?> = _downloadSuccessMessage.asStateFlow()

    fun clearMessages() {
        _downloadErrorMessage.value = null
        _downloadSuccessMessage.value = null
    }

    init {
        loadBookDetails()
        checkLocalFiles()
        viewModelScope.launch {
            resolvePdfUrl()
        }
    }

    fun checkLocalFiles() {
        val pdfFile = File(booksDir, "$bookId.pdf")
        _isPdfDownloaded.value = pdfFile.exists() && pdfFile.length() > 0

        val fullFile = File(booksDir, "${bookId}_full.md")
        _isFullBookDownloaded.value = fullFile.exists() && fullFile.length() > 0

        // Find remote book URL if available in cached books
        val cached = syncManager.cachedBooks.value.find {
            it.id == bookId || it.slug == bookId
        }
        if (cached != null) {
            val url = cached.pdfUrl ?: cached.pdfDriveUrl
            if (!url.isNullOrBlank()) _remotePdfUrl.value = url
            if (!cached.pdfPath.isNullOrBlank()) _remotePdfPath.value = cached.pdfPath
        }
    }

    private fun loadBookDetails() {
        // 1. Immediately populate from cachedBooks + permanent local cover so UI renders instantaneously offline
        val cached = syncManager.cachedBooks.value.find { it.id == bookId || it.slug == bookId }
        val diskCover = syncManager.getLocalCoverFile(bookId)?.absolutePath
        if (cached != null) {
            _book.value = Book(
                id = cached.id,
                title = cached.title,
                author = cached.author,
                filePath = cached.localSummaryPath ?: cached.localFullBookPath ?: "",
                coverPath = diskCover ?: cached.localCoverPath ?: cached.coverUrl,
                chapterCount = 1,
                description = cached.subtitle ?: cached.tagline
            )
        }

        // Save cover locally as compressed WebP ONCE if missing on disk
        if (diskCover == null && cached != null && (!cached.coverUrl.isNullOrBlank() || !cached.coverPath.isNullOrBlank())) {
            viewModelScope.launch {
                val savedCover = syncManager.ensureCoverSavedLocally(cached.id, cached.coverUrl, cached.coverPath)
                if (savedCover != null) {
                    _book.value = _book.value?.copy(coverPath = savedCover.absolutePath)
                }
            }
        }

        viewModelScope.launch {
            // Check Room first
            var local = repository.getBookById(bookId)
            var chaps = repository.getChaptersForBookSync(bookId)
            if (local != null) {
                val bestCover = syncManager.getLocalCoverFile(bookId)?.absolutePath ?: local.coverPath
                _book.value = if (bestCover != local.coverPath) local.copy(coverPath = bestCover) else local
                if (chaps.isNotEmpty()) {
                    _chapters.value = chaps
                }
            }

            // Check disk files directly (summary or full)
            val summaryFile = File(booksDir, "${bookId}_summary.md")
            val fullFile = File(booksDir, "${bookId}_full.md")
            val existingFile = when {
                summaryFile.exists() && summaryFile.length() > 0 -> summaryFile
                fullFile.exists() && fullFile.length() > 0 -> fullFile
                else -> null
            }

            if (existingFile != null && (local == null || chaps.isEmpty() || local.filePath.isBlank())) {
                val isFull = existingFile == fullFile
                val defaultTitle = cached?.title ?: local?.title ?: bookId
                val bestCover = syncManager.getLocalCoverFile(bookId)?.absolutePath
                    ?: cached?.localCoverPath ?: cached?.coverUrl ?: local?.coverPath
                val imported = repository.importDownloadedBook(
                    file = existingFile,
                    bookId = bookId,
                    title = if (isFull) "$defaultTitle (সম্পূর্ণ)" else defaultTitle,
                    author = cached?.author ?: local?.author,
                    coverPath = bestCover
                )
                if (imported != null) {
                    _book.value = imported
                    _chapters.value = repository.getChaptersForBookSync(bookId)
                }
            }

            // If still null (not in local catalog, Room, or disk), try Firestore with a 1500ms timeout
            if (_book.value == null) {
                try {
                    val doc = withTimeoutOrNull(1500L) {
                        firestore.collection("books").document(bookId).get().await()
                    }
                    if (doc != null && doc.exists()) {
                        val title = doc.getString("title") ?: "বই"
                        val author = doc.getString("author")
                        val coverUrl = doc.getString("coverUrl")
                        val subtitle = doc.getString("subtitle")
                        val savedCover = syncManager.ensureCoverSavedLocally(doc.id, coverUrl, doc.getString("coverPath"))
                        _book.value = Book(
                            id = doc.id,
                            title = title,
                            author = author,
                            filePath = "",
                            coverPath = savedCover?.absolutePath ?: coverUrl,
                            chapterCount = 1,
                            description = subtitle
                        )
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            // Fallback: If _book.value is still null but disk file exists, create Book object from disk file!
            if (_book.value == null && existingFile != null) {
                _book.value = Book(
                    id = bookId,
                    title = cached?.title ?: bookId,
                    author = cached?.author,
                    filePath = existingFile.absolutePath,
                    coverPath = syncManager.getLocalCoverFile(bookId)?.absolutePath ?: cached?.localCoverPath ?: cached?.coverUrl,
                    chapterCount = _chapters.value.size.coerceAtLeast(1),
                    description = cached?.subtitle ?: ""
                )
            }

            var localBook = repository.getBookById(bookId)
            var chapList = repository.getChaptersForBookSync(bookId)

            if (localBook == null || chapList.isEmpty() || localBook.filePath.isBlank()) {
                val downloaded = syncManager.ensureBookDownloadedOnDemand(bookId, isFull = false)
                if (downloaded != null && downloaded.exists()) {
                    localBook = repository.getBookById(bookId)
                    chapList = repository.getChaptersForBookSync(bookId)
                }
            }

            if (localBook != null) {
                val bestCover = syncManager.getLocalCoverFile(bookId)?.absolutePath ?: localBook.coverPath
                _book.value = if (bestCover != localBook.coverPath) localBook.copy(coverPath = bestCover) else localBook
                _chapters.value = chapList
            }
            checkLocalFiles()
            resolvePdfUrl()
            repository.getChaptersForBook(bookId).collect {
                if (it.isNotEmpty()) {
                    _chapters.value = it
                }
            }
        }
        viewModelScope.launch {
            _history.value = repository.getHistoryForBook(bookId)
        }
    }

    suspend fun resolvePdfUrl(): Pair<String?, String?> = withContext(Dispatchers.IO) {
        if (!_remotePdfUrl.value.isNullOrBlank() || !_remotePdfPath.value.isNullOrBlank()) {
            return@withContext Pair(_remotePdfUrl.value, _remotePdfPath.value)
        }

        // 1. Check in local cachedBooks — if book is already in local catalog, NEVER hit Firestore again
        val cached = syncManager.cachedBooks.value.find {
            it.id == bookId ||
            it.slug == bookId ||
            (_book.value?.title != null && it.title.equals(_book.value?.title, ignoreCase = true))
        }
        if (cached != null) {
            val cachedUrl = cached.pdfUrl ?: cached.pdfDriveUrl
            if (!cachedUrl.isNullOrBlank()) _remotePdfUrl.value = cachedUrl
            if (!cached.pdfPath.isNullOrBlank()) _remotePdfPath.value = cached.pdfPath
            return@withContext Pair(cachedUrl, cached.pdfPath)
        }

        // 2. Fallback: Only query Firestore if book was not found in local catalog at all
        try {
            val doc = withTimeoutOrNull(2000L) {
                firestore.collection("books").document(bookId).get().await()
            }
            if (doc != null && doc.exists()) {
                val url = doc.getString("pdfUrl") ?: doc.getString("pdfDriveUrl")
                val path = doc.getString("pdfPath")
                if (!url.isNullOrBlank() || !path.isNullOrBlank()) {
                    _remotePdfUrl.value = url
                    _remotePdfPath.value = path
                    return@withContext Pair(url, path)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        Pair(null, null)
    }

    fun downloadPdf() {
        if (_isPdfDownloaded.value) return
        _pdfDownloadProgress.value = 0
        _downloadErrorMessage.value = null
        _downloadSuccessMessage.value = null

        viewModelScope.launch {
            val (resolvedUrl, resolvedPath) = resolvePdfUrl()
            val currentTitle = _book.value?.title

            val result = syncManager.downloadPdfManually(
                bookId = bookId,
                providedPdfUrl = resolvedUrl,
                providedPdfPath = resolvedPath,
                bookTitle = currentTitle,
                onProgress = { progress ->
                    _pdfDownloadProgress.value = progress
                }
            )

            result.fold(
                onSuccess = { file ->
                    _pdfDownloadProgress.value = null
                    _isPdfDownloaded.value = file.exists() && file.length() > 0
                    _downloadSuccessMessage.value = "পিডিএফ সফলভাবে ডাউনলোড করা হয়েছে!"
                },
                onFailure = { error ->
                    _pdfDownloadProgress.value = null
                    _downloadErrorMessage.value = error.localizedMessage ?: "পিডিএফ ডাউনলোড ব্যর্থ হয়েছে"
                }
            )
        }
    }

    fun getPdfFileUri(context: Context): Uri? {
        val file = File(booksDir, "$bookId.pdf")
        if (!file.exists() || file.length() == 0L) return null
        return try {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun playChapter(chapterIndex: Int) {
        val currentBook = _book.value ?: return
        player.loadAndPlayBook(
            book = currentBook,
            startChapterIndex = chapterIndex,
            startChunkIndex = 0,
            autoPlay = true
        )
    }

    fun continueListening() {
        val currentBook = _book.value ?: return
        val savedHistory = _history.value
        val startChapter = savedHistory?.chapterIndex ?: 0
        val startChunk = savedHistory?.chunkIndex ?: 0

        player.loadAndPlayBook(
            book = currentBook,
            startChapterIndex = startChapter,
            startChunkIndex = startChunk,
            autoPlay = true
        )
    }

    fun openFullBook(
        onSuccess: (fullBookId: String) -> Unit,
        onError: (String) -> Unit
    ) {
        val fullFile = File(booksDir, "${bookId}_full.md")
        val fullBookId = "${bookId}_full"

        // 1. If full book file exists and is non-empty, open it immediately
        if (fullFile.exists() && fullFile.length() > 0) {
            _isFullBookDownloaded.value = true
            viewModelScope.launch {
                val currentBook = _book.value
                repository.importDownloadedBook(
                    file = fullFile,
                    bookId = fullBookId,
                    title = if (currentBook != null) "${currentBook.title} (সম্পূর্ণ)" else "সম্পূর্ণ বই",
                    author = currentBook?.author,
                    coverPath = currentBook?.coverPath
                )
                onSuccess(fullBookId)
            }
            return
        }

        val summaryFile = File(booksDir, "${bookId}_summary.md")
        val cached = syncManager.cachedBooks.value.find { it.id == bookId || it.slug == bookId }
        val hasDistinctFullRemote = cached != null && (
            (!cached.fullBookMdUrl.isNullOrBlank() && cached.fullBookMdUrl != cached.summaryMdUrl) ||
                (!cached.fullBookMdPath.isNullOrBlank() && cached.fullBookMdPath != cached.summaryMdPath)
            )

        // 2. If there is no separate full-book file in catalog and summary exists locally, open immediately offline
        if (!hasDistinctFullRemote && summaryFile.exists() && summaryFile.length() > 0) {
            viewModelScope.launch {
                val currentBook = _book.value
                val bestCover = syncManager.getLocalCoverFile(bookId)?.absolutePath ?: currentBook?.coverPath
                repository.importDownloadedBook(
                    file = summaryFile,
                    bookId = bookId,
                    title = currentBook?.title ?: "বই",
                    author = currentBook?.author,
                    coverPath = bestCover
                )
                repository.importDownloadedBook(
                    file = summaryFile,
                    bookId = fullBookId,
                    title = if (currentBook != null) "${currentBook.title} (সম্পূর্ণ)" else "সম্পূর্ণ বই",
                    author = currentBook?.author,
                    coverPath = bestCover
                )
                onSuccess(fullBookId)
            }
            return
        }

        // 3. Download full book ONCE if online; gracefully fall back to local summary if offline
        viewModelScope.launch {
            _isDownloadingFullBook.value = true
            try {
                var fullUrl = cached?.fullBookMdUrl
                var fullPath = cached?.fullBookMdPath

                // Only query Firestore if book was not in local catalog at all
                if (cached == null && fullUrl.isNullOrBlank() && fullPath.isNullOrBlank()) {
                    val doc = withTimeoutOrNull(2500L) {
                        firestore.collection("books").document(bookId).get().await()
                    }
                    if (doc != null && doc.exists()) {
                        fullUrl = doc.getString("fullBookMdUrl")
                        fullPath = doc.getString("fullBookMdPath")
                    }
                }

                val downloadSuccess = if (!fullUrl.isNullOrBlank() || !fullPath.isNullOrBlank()) {
                    syncManager.downloadMarkdownFile(
                        url = fullUrl,
                        storagePath = fullPath,
                        destination = fullFile
                    )
                } else {
                    false
                }

                _isDownloadingFullBook.value = false
                if (downloadSuccess && fullFile.exists() && fullFile.length() > 0) {
                    _isFullBookDownloaded.value = true
                    val currentBook = _book.value
                    val bestCover = syncManager.getLocalCoverFile(bookId)?.absolutePath ?: currentBook?.coverPath
                    repository.importDownloadedBook(
                        file = fullFile,
                        bookId = fullBookId,
                        title = if (currentBook != null) "${currentBook.title} (সম্পূর্ণ)" else "সম্পূর্ণ বই",
                        author = currentBook?.author,
                        coverPath = bestCover
                    )
                    syncManager.updateCachedBooks(syncManager.cachedBooks.value)
                    onSuccess(fullBookId)
                } else if (summaryFile.exists() && summaryFile.length() > 0) {
                    // Offline fallback to local summary file
                    val currentBook = _book.value
                    val bestCover = syncManager.getLocalCoverFile(bookId)?.absolutePath ?: currentBook?.coverPath
                    repository.importDownloadedBook(
                        file = summaryFile,
                        bookId = fullBookId,
                        title = if (currentBook != null) "${currentBook.title} (সম্পূর্ণ)" else "সম্পূর্ণ বই",
                        author = currentBook?.author,
                        coverPath = bestCover
                    )
                    onSuccess(fullBookId)
                } else {
                    onError("বইটি অফলাইনে পড়ার জন্য পূর্বে ডাউনলোড করা থাকতে হবে। অনুগ্রহ করে ইন্টারনেট সংযোগ চেক করুন।")
                }
            } catch (e: Exception) {
                _isDownloadingFullBook.value = false
                if (summaryFile.exists() && summaryFile.length() > 0) {
                    onSuccess(fullBookId)
                } else {
                    onError("বইটি অফলাইনে পড়ার জন্য পূর্বে ডাউনলোড করা থাকতে হবে। অনুগ্রহ করে ইন্টারনেট সংযোগ চালু করুন।")
                }
            }
        }
    }
}

