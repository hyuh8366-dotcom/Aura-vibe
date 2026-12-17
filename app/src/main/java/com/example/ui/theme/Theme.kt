package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class SpicetifyThemePreset(val label: String, val accent: Color) {
    SPOTIFY_GREEN("Spotify Classic", SpotifyGreen),
    SPICETIFY_VIOLET("Spicetify Violet", Color(0xFF8B5CF6)),
    CYBER_CYAN("Cyber Cyan", Color(0xFF06B6D4)),
    CRIMSON_PULSE("Crimson Pulse", Color(0xFFF43F5E)),
    GOLD_AURA("Gold Edition", Color(0xFFF59E0B))
}

@Composable
fun VibeAuraTheme(
    accentColor: Color = SpotifyGreen,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = accentColor,
        onPrimary = SpotifyDeepBlack,
        primaryContainer = accentColor,
        onPrimaryContainer = SpotifyDeepBlack,
        secondary = AuraViolet,
        onSecondary = SpotifyWhite,
        tertiary = AuraTeal,
        onTertiary = SpotifyWhite,
        background = SpotifyBlack,
        onBackground = SpotifyWhite,
        surface = SpotifySurface,
        onSurface = SpotifyWhite,
        surfaceVariant = SpotifyCard,
        onSurfaceVariant = SpotifyGray,
        surfaceContainer = SpotifyCard,
        surfaceContainerHigh = SpotifyCardElevated,
        outline = SpotifyOutline,
        error = SpotifyError,
        onError = SpotifyWhite
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VibeAuraTypography,
        content = content
    )
}
