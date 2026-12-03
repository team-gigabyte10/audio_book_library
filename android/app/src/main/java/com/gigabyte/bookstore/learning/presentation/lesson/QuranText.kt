package com.gigabyte.bookstore.learning.presentation.lesson

import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.TextUnit
import com.gigabyte.bookstore.R

/** Amiri Regular (SIL OFL, license in assets/licenses/Amiri-OFL.txt) — classical Naskh Quranic font with full Uthmani diacritics. */
internal val QuranFontFamily = FontFamily(Font(R.font.amiri_regular))

internal fun isQuranItem(itemId: String): Boolean = itemId.startsWith("qr-")

/**
 * Returns true if [raw] is a placeholder ayah reference label (e.g., "সূরা ইয়াসীন আয়াত 1")
 * rather than actual Bangla phonetic pronunciation.
 */
internal fun isPlaceholderQuranPronunciation(raw: String?): Boolean {
    if (raw.isNullOrBlank()) return true
    val trimmed = raw.trim()
    return (trimmed.startsWith("সূরা ") && (trimmed.contains("আয়াত ") || trimmed.contains("আয়াত "))) ||
        Regex("^আ[য়য]াত\\s*[0-9০-৯]+$").matches(trimmed)
}

/**
 * Quranic Arabic text: Amiri Mushaf font, Right-to-left, Normal weight (avoids synthetic bold
 * smudging harakat), generous 2.05x line height + font padding so Uthmani marks never clip.
 */
internal fun quranTextStyle(fontSize: TextUnit, bold: Boolean = false): TextStyle = TextStyle(
    fontFamily = QuranFontFamily,
    fontSize = fontSize,
    lineHeight = fontSize * 2.05f,
    fontWeight = FontWeight.Normal,
    textDirection = TextDirection.Rtl,
    textAlign = TextAlign.Right,
    platformStyle = PlatformTextStyle(includeFontPadding = true)
)

