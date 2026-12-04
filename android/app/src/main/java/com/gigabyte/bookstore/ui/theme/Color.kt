package com.gigabyte.bookstore.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * Lifts low-luminance accent colors when rendered over dark card surfaces so
 * icons, badges, and text maintain accessible contrast in Dark Mode.
 */
fun Color.adaptiveForDark(isDark: Boolean): Color {
    if (!isDark) return this
    return if (luminance() < 0.35f) {
        lerp(this, Color.White, 0.48f)
    } else {
        this
    }
}

@Composable
fun Color.adaptiveAccent(): Color = adaptiveForDark(LocalIsDarkTheme.current)

val TealPrimary = Color(0xFF00695C)
val TealOnPrimary = Color(0xFFFFFFFF)
val TealPrimaryContainer = Color(0xFFB2DFDB)
val TealOnPrimaryContainer = Color(0xFF004D40)

val AmberSecondary = Color(0xFFC77700)
val AmberOnSecondary = Color(0xFFFFFFFF)
val AmberSecondaryContainer = Color(0xFFFFE082)
val AmberOnSecondaryContainer = Color(0xFF4D2C00)

val DarkTealPrimary = Color(0xFF80CBC4)
val DarkTealOnPrimary = Color(0xFF003730)
val DarkTealPrimaryContainer = Color(0xFF004D40)
val DarkTealOnPrimaryContainer = Color(0xFFB2DFDB)

val DarkAmberSecondary = Color(0xFFFFB74D)
val DarkAmberOnSecondary = Color(0xFF4A2800)
val DarkAmberSecondaryContainer = Color(0xFF6B3B00)
val DarkAmberOnSecondaryContainer = Color(0xFFFFE082)

// Dedicated Status Bar & App Bar Colors
val LightStatusBarColor = Color(0xFF003830) // Deep Forest Teal for Status Bar
val LightAppBarColor = Color(0xFF00695C)    // Vibrant Primary Teal for AppBar
val LightAppBarTitleColor = Color(0xFFFFFFFF)

val DarkStatusBarColor = Color(0xFF070E0D)  // Deep Midnight Black for Status Bar
val DarkAppBarColor = Color(0xFF162B27)     // Dark Slate Teal for AppBar
val DarkAppBarTitleColor = Color(0xFFE0F2F1)

// Ambient Canvas Backgrounds & Card Surfaces
val LightAppBackground = Color(0xFFF5FAF8) // Soothing soft sage mist canvas
val DarkAppBackground = Color(0xFF091211)  // Deep obsidian midnight slate

val LightSurfaceCard = Color(0xFFFFFFFF)
val DarkSurfaceCard = Color(0xFF122220)

val LightCardBorder = Color(0x1F004D40)
val DarkCardBorder = Color(0x3380CBC4)

val GoldenAccent = Color(0xFFFFD54F)

