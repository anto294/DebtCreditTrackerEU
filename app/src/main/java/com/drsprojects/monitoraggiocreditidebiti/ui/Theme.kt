package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    /** True if the dark theme must be used, given the system state. */
    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }

    fun dark(systemDark: Boolean): Boolean = isDark(systemDark)
}

/** Main color palettes, each with colors for light and dark theme (ARGB values). */
enum class ColorPalette(
    private val primaryLight: Long,
    private val containerLight: Long,
    private val onContainerLight: Long,
    private val primaryDark: Long,
    private val containerDark: Long,
    private val onContainerDark: Long,
    private val onPrimaryDark: Long,
    val isDynamic: Boolean = false,
) {
    GREEN(0xFF00675B, 0xFFA3F3E4, 0xFF00201C, 0xFF88D6C9, 0xFF005047, 0xFFA3F3E4, 0xFF003731),
    BLUE(0xFF1F5FAD, 0xFFD3E3FF, 0xFF001C3B, 0xFFA8C8FF, 0xFF00468A, 0xFFD3E3FF, 0xFF00315F),
    PURPLE(0xFF6750A4, 0xFFEADDFF, 0xFF21005D, 0xFFD0BCFF, 0xFF4F378B, 0xFFEADDFF, 0xFF381E72),
    ORANGE(0xFF9A4B00, 0xFFFFDBC7, 0xFF331200, 0xFFFFB68A, 0xFF733700, 0xFFFFDBC7, 0xFF552000),

    /** System colors (Android 12+). Below that version it uses the green palette. */
    DYNAMIC(0xFF00675B, 0xFFA3F3E4, 0xFF00201C, 0xFF88D6C9, 0xFF005047, 0xFFA3F3E4, 0xFF003731, isDynamic = true);

    /** Accent (tertiary) color used with the primary one in gradients. */
    private fun accentLight(): Long = when (this) {
        GREEN -> 0xFF3B6FB6
        BLUE -> 0xFF00897B
        PURPLE -> 0xFFC2185B
        ORANGE -> 0xFF2E7D32
        DYNAMIC -> 0xFF3B6FB6
    }

    /** Light accent for the dark theme, where text on the gradient is dark. */
    private fun accentDark(): Long = when (this) {
        GREEN -> 0xFFA8C8FF
        BLUE -> 0xFF80CBC4
        PURPLE -> 0xFFF48FB1
        ORANGE -> 0xFFA5D6A7
        DYNAMIC -> 0xFFA8C8FF
    }

    /** Color shown for the palette in the picker. */
    fun previewColor(): Color = Color(primaryLight)

    fun scheme(dark: Boolean, context: Context): ColorScheme =
        if (isDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            fixedScheme(dark)
        }

    /** Scheme with the palette's fixed colors (no system colors). */
    fun fixedScheme(dark: Boolean): ColorScheme =
        if (dark) {
            darkColorScheme(
                primary = Color(primaryDark),
                onPrimary = Color(onPrimaryDark),
                primaryContainer = Color(containerDark),
                onPrimaryContainer = Color(onContainerDark),
                secondaryContainer = Color(containerDark),
                onSecondaryContainer = Color(onContainerDark),
                tertiary = Color(accentDark()),
                onTertiary = Color(0xFF101414),
                background = DarkBackground,
                surface = DarkBackground,
                surfaceContainer = DarkSurface,
            )
        } else {
            lightColorScheme(
                primary = Color(primaryLight),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(containerLight),
                onPrimaryContainer = Color(onContainerLight),
                secondaryContainer = Color(containerLight),
                onSecondaryContainer = Color(onContainerLight),
                tertiary = Color(accentLight()),
                onTertiary = Color(0xFFFFFFFF),
                background = LightBackground,
                surface = LightBackground,
                surfaceContainer = LightSurface,
            )
        }
}

data class ThemeSettings(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val palette: ColorPalette = ColorPalette.GREEN,
)

private val LightBackground = Color(0xFFF8FAF9)
private val LightSurface = Color(0xFFE9EFED)
private val DarkBackground = Color(0xFF101414)
private val DarkSurface = Color(0xFF1C2422)

/** Rounded corners on every component: fields, cards, sheets. */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** The single app theme: colors from the settings, same shapes everywhere. */
@Composable
fun AppTheme(settings: ThemeSettings, content: @Composable () -> Unit) {
    val dark = settings.mode.isDark(isSystemInDarkTheme())
    MaterialTheme(
        colorScheme = settings.palette.scheme(dark, LocalContext.current),
        shapes = AppShapes,
        content = content,
    )
}

@Composable
fun LedgerTheme(settings: ThemeSettings, content: @Composable () -> Unit) = AppTheme(settings, content)
