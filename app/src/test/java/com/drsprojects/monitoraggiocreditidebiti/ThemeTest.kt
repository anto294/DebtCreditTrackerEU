package com.drsprojects.monitoraggiocreditidebiti

import androidx.compose.ui.graphics.luminance
import com.drsprojects.monitoraggiocreditidebiti.ui.ColorPalette
import com.drsprojects.monitoraggiocreditidebiti.ui.ThemeMode
import com.drsprojects.monitoraggiocreditidebiti.ui.ThemeSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {

    @Test
    fun systemModeFollowsTheSystem() {
        assertEquals(true, ThemeMode.SYSTEM.isDark(systemDark = true))
        assertEquals(false, ThemeMode.SYSTEM.isDark(systemDark = false))
    }

    @Test
    fun lightAndDarkModesAreFixed() {
        assertEquals(false, ThemeMode.LIGHT.isDark(systemDark = true))
        assertEquals(true, ThemeMode.DARK.isDark(systemDark = false))
    }

    @Test
    fun everyPaletteHasItsOwnPreviewColor() {
        val colors = ColorPalette.entries.filter { !it.isDynamic }.map { it.previewColor() }
        assertEquals(colors.size, colors.toSet().size)
    }

    @Test
    fun defaultsAreSystemAndGreen() {
        val defaults = ThemeSettings()
        assertEquals(ThemeMode.SYSTEM, defaults.mode)
        assertEquals(ColorPalette.GREEN, defaults.palette)
    }

    @Test
    fun textOnTheGradientHasEnoughContrast() {
        ColorPalette.entries.filter { !it.isDynamic }.forEach { palette ->
            listOf(false, true).forEach { dark ->
                val scheme = palette.fixedScheme(dark)
                listOf(scheme.primary, scheme.tertiary).forEach { background ->
                    val a = scheme.onPrimary.luminance() + 0.05f
                    val b = background.luminance() + 0.05f
                    val contrast = maxOf(a, b) / minOf(a, b)
                    assertTrue("$palette dark=$dark: $contrast", contrast >= 4f)
                }
            }
        }
    }

    @Test
    fun lightAndDarkSchemesDiffer() {
        ColorPalette.entries.filter { !it.isDynamic }.forEach { palette ->
            assertNotEquals(palette.fixedScheme(dark = false).primary, palette.fixedScheme(dark = true).primary)
        }
    }
}
