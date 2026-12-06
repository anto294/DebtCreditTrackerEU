package com.drsprojects.monitoraggiocreditidebiti

import androidx.compose.ui.graphics.Color
import com.drsprojects.monitoraggiocreditidebiti.ui.ColorPalette
import com.drsprojects.monitoraggiocreditidebiti.ui.Hero
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HeroContrastTest {

    @Test
    fun contrastOfBlackAndWhiteIsTheMaximum() {
        assertEquals(21.0, Hero.contrast(Color.Black, Color.White), 0.01)
        assertEquals(1.0, Hero.contrast(Color.White, Color.White), 0.01)
    }

    @Test
    fun textOnThePrimaryColorIsReadableInEveryPalette() {
        for (palette in ColorPalette.entries.filter { !it.isDynamic }) {
            for (dark in listOf(false, true)) {
                val scheme = palette.fixedScheme(dark)
                assertTrue(
                    "$palette dark=$dark: ${Hero.contrast(scheme.onPrimary, scheme.primary)}",
                    Hero.contrast(scheme.onPrimary, scheme.primary) >= Hero.MIN_CONTRAST,
                )
            }
        }
    }

    @Test
    fun thePanelIsAGradientOnlyWhereTheTextStaysReadableOnBothEnds() {
        for (palette in ColorPalette.entries.filter { !it.isDynamic }) {
            for (dark in listOf(false, true)) {
                val scheme = palette.fixedScheme(dark)
                if (Hero.useGradient(scheme)) {
                    assertTrue(Hero.contrast(scheme.onPrimary, scheme.tertiary) >= Hero.MIN_CONTRAST)
                }
            }
        }
    }
}
