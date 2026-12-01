package com.gigabyte.bookstore.presentation.lastread

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gigabyte.bookstore.data.local.entities.PlaybackHistoryEntity
import com.gigabyte.bookstore.learning.data.ContinueLesson
import com.gigabyte.bookstore.presentation.components.AppBackground
import com.gigabyte.bookstore.presentation.components.ThemedTopAppBar

@Composable
fun LastReadScreen(
    viewModel: LastReadViewModel,
    onBackClick: () -> Unit,
    onOpenPlayer: (String, Int) -> Unit,
    onOpenBookDetails: (String) -> Unit,
    onOpenLibrary: () -> Unit = {},
    onOpenLesson: (String) -> Unit,
    onOpenCourseSyllabus: (String) -> Unit = {},
    onOpenIntro: (String) -> Unit = {}
) {
    val playbackHistoryList by viewModel.playbackHistoryList.collectAsStateWithLifecycle()
    val continueLesson by viewModel.continueLesson.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    val hasBooks = playbackHistoryList.isNotEmpty()
    val hasEnglishLesson = continueLesson != null
    val hasAnyRead = hasBooks || hasEnglishLesson

    Scaffold(
        topBar = {
            ThemedTopAppBar(
                title = {
                    Column {
                        Text(
                            text = "সর্বশেষ পড়া ও শোনা",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = if (hasAnyRead) "আপনার সাম্প্রতিক পড়া ও শোনার অগ্রগতি" else "সাম্প্রতিক অগ্রগতি",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE0F2F1)
                        )
                    }
                },
                titleContentColor = Color.White,
                navigationIconContentColor = Color.White,
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ফিরে যান",
                            tint = Color.White
                        )
                    }
                }
            )
        }
    ) { padding ->
        AppBackground(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!hasAnyRead) {
                // Empty state when NOTHING has been read yet
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                shape = CircleShape,
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            Text(
                                text = "কোনো পড়ার ইতিহাস পাওয়া যায়নি",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(
                                text = "আপনি এখনো কোনো বই বা কোর্স লেসন পড়া শুরু করেননি। আপনার পঠিত বই ও চলমান লেসনের অগ্রগতি এখানে স্বয়ংক্রিয়ভাবে সংরক্ষিত থাকবে।",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Audiobooks & Bundle Books Section (ONLY if user actually played/read books)
                    if (hasBooks) {
                        item {
                            SectionHeader(
                                title = "📚 বই ও অডিওবুক হিস্ট্রি",
                                subtitle = "আপনার সর্বশেষ পড়া ও শোনা বইসমূহ"
                            )
                        }

                        items(playbackHistoryList, key = { it.bookId }) { history ->
                            val isCurrentBookPlaying = playbackState.isPlaying && playbackState.bookId == history.bookId
                            AudiobookHistoryCard(
                                history = history,
                                isPlaying = isCurrentBookPlaying,
                                onPlay = {
                                    viewModel.playHistoryBook(history)
                                    onOpenPlayer(history.bookId, history.chapterIndex)
                                },
                                onOpenBook = {
                                    onOpenBookDetails(history.bookId)
                                }
                            )
                        }
                    }

                    // 2. Active Spoken / Learning Course Section (dynamic per lesson language)
                    continueLesson?.let { activeLesson ->
                        val courseMeta = resolveLastReadCourseMeta(activeLesson.lessonId)
                        item {
                            SectionHeader(
                                title = courseMeta.sectionTitle,
                                subtitle = "আপনার চলমান ও সর্বশেষ অনুশীলন করা লেসন"
                            )
                        }

                        item {
                            EnglishCourseLastReadCard(
                                continueLesson = activeLesson,
                                badgeLabel = courseMeta.badgeLabel,
                                subtitleLabel = courseMeta.subtitleLabel,
                                onContinueLesson = {
                                    onOpenLesson(activeLesson.lessonId)
                                },
                                onOpenCourse = {
                                    onOpenCourseSyllabus(courseMeta.syllabusCourseKey)
                                }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String
) {
    Column(modifier = Modifier.padding(top = 4.dp)) {
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AudiobookHistoryCard(
    history: PlaybackHistoryEntity,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onOpenBook: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, Color(0xFF1565C0).copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1565C0).copy(alpha = 0.15f),
                            Color(0xFF0D47A1).copy(alpha = 0.04f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = Color(0xFF1565C0),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "🎧 অডিওবুক",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    if (isPlaying) {
                        Surface(
                            color = Color(0xFF10B981).copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "▶ এখন বাজছে",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = history.bookTitle,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = "লেখক: ${history.author.orEmpty().ifBlank { "অজানা" }} • অধ্যায়: ${history.chapterTitle}",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (history.totalChunks > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    val progress = (history.chunkIndex + 1).toFloat() / history.totalChunks.coerceAtLeast(1)
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = Color(0xFF1565C0),
                        trackColor = Color(0xFF1565C0).copy(alpha = 0.2f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "অধ্যায় অগ্রগতি",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${((progress * 100).toInt()).coerceIn(0, 100)}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1565C0)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onPlay,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Headphones else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isPlaying) "প্লেয়ারে যান" else "শুনুন",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenBook,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFF1565C0).copy(alpha = 0.5f))
                    ) {
                        Text("বিবরণ")
                    }
                }
            }
        }
    }
}

private data class LastReadCourseMeta(
    val sectionTitle: String,
    val badgeLabel: String,
    val subtitleLabel: String,
    val syllabusCourseKey: String
)

private fun resolveLastReadCourseMeta(lessonId: String): LastReadCourseMeta {
    val id = lessonId.trim().lowercase()
    return when {
        id.startsWith("qr-") -> LastReadCourseMeta("📖 সহজে কুরআন শিক্ষা", "📖 কুরআন শিক্ষা", "সহীহ তিলাওয়াত ও তাজবীদ অনুশীলন", "quran")
        id.startsWith("bd-") -> LastReadCourseMeta("🇧🇩 বাংলা আঞ্চলিক ভাষা", "🇧🇩 আঞ্চলিক ভাষা", "১০টি অঞ্চলের তুলনামূলক কথোপকথন", "regional_bangla")
        id.startsWith("jp-") || id.startsWith("ja-") -> LastReadCourseMeta("🇯🇵 জাপানি ভাষা কোর্স", "🇯🇵 জাপানি স্পোকেন", "সহজ নিয়মে জাপানি ভাষা ও JLPT প্রস্তুতি", "jp_standard")
        id.startsWith("zh-") -> LastReadCourseMeta("🇨🇳 চাইনিজ (ম্যান্ডারিন) কোর্স", "🇨🇳 চাইনিজ স্পোকেন", "পিনইন ও দৈনন্দিন ম্যান্ডারিন কথোপকথন", "zh_hsk1")
        id.startsWith("de-") -> LastReadCourseMeta("🇩🇪 জার্মান ভাষা কোর্স", "🇩🇪 জার্মান স্পোকেন", "A1/A2/B1 ও প্রফেশনাল জার্মান অনুশীলন", "de_standard")
        id.startsWith("ar-") -> LastReadCourseMeta("🇸🇦 আরবি স্পোকেন কোর্স", "🇸🇦 আরবি স্পোকেন", "দৈনন্দিন ও গাল্ফ প্রবাস আরবি কথোপকথন", "ar_standard")
        id.startsWith("ko-") -> LastReadCourseMeta("🇰🇷 কোরিয়ান ভাষা কোর্স", "🇰🇷 কোরিয়ান স্পোকেন", "হাঙ্গুল ও EPS-TOPIK কথোপকথন", "ko_standard")
        id.startsWith("ur-") -> LastReadCourseMeta("🇵🇰 উর্দু স্পোকেন কোর্স", "🇵🇰 উর্দু স্পোকেন", "সহজ নিয়মে মার্জিত উর্দু কথোপকথন", "ur_standard")
        id.startsWith("hi-") -> LastReadCourseMeta("🇮🇳 হিন্দি স্পোকেন কোর্স", "🇮🇳 হিন্দি স্পোকেন", "সহজ নিয়মে দৈনন্দিন কথ্য হিন্দি", "hi_standard")
        id.startsWith("past") || id.contains("-past-") -> LastReadCourseMeta("🇬🇧 স্পোকেন ইংলিশ মাস্টারক্লাস", "🇬🇧 স্পোকেন ইংলিশ", "অতীত কাল ও দৈনন্দিন ইংরেজি অনুশীলন", "past")
        id.startsWith("fut") || id.contains("-future-") -> LastReadCourseMeta("🇬🇧 স্পোকেন ইংলিশ মাস্টারক্লাস", "🇬🇧 স্পোকেন ইংলিশ", "ভবিষ্যৎ কাল ও ইংরেজি অনুশীলন", "future")
        else -> LastReadCourseMeta("🇬🇧 স্পোকেন ইংলিশ মাস্টারক্লাস", "🇬🇧 স্পোকেন ইংলিশ", "সহজ নিয়মে স্পোকেন ইংলিশ অনুশীলন", "present")
    }
}

@Composable
private fun EnglishCourseLastReadCard(
    continueLesson: ContinueLesson,
    badgeLabel: String = "🇬🇧 স্পোকেন ইংলিশ",
    subtitleLabel: String = "সহজ নিয়মে স্পোকেন অনুশীলন",
    onContinueLesson: () -> Unit,
    onOpenCourse: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, Color(0xFF00796B).copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF00796B).copy(alpha = 0.16f),
                            Color(0xFF004D40).copy(alpha = 0.05f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = Color(0xFF00796B),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = badgeLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        color = if (continueLesson.isDone) Color(0xFF10B981).copy(alpha = 0.2f) else Color(0xFFD97706).copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (continueLesson.isDone) "✓ সম্পন্ন" else "⏱️ চলমান লেসন",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (continueLesson.isDone) Color(0xFF10B981) else Color(0xFFD97706),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = continueLesson.title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitleLabel,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onContinueLesson,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00796B)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (continueLesson.isDone) "পুনরায় পড়ুন" else "চালিয়ে যান", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onOpenCourse,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFF00796B).copy(alpha = 0.5f))
                    ) {
                        Text("সিলেবাস")
                    }
                }
            }
        }
    }
}
