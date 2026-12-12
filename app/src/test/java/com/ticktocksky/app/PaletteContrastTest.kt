package com.ticktocksky.app

import com.ticktocksky.app.model.ClockTheme
import com.ticktocksky.app.ui.theme.ClockPalettes
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies >= 4.5:1 WCAG figure-ground contrast across EVERY Clocksmith dial theme
 * and Toybox locked states.
 */
class PaletteContrastTest {

    @Test
    fun allClocksmithThemes_meetWcag45To1Contrast() {
        for (theme in ClockTheme.entries) {
            val p = ClockPalettes.forTheme(theme)

            val numeralContrast = ClockPalettes.contrastRatio(p.numeralInkArgb, p.dialSurfaceArgb)
            val hourHandContrast = ClockPalettes.contrastRatio(p.hourHandArgb, p.dialSurfaceArgb)
            val minuteHandContrast = ClockPalettes.contrastRatio(p.minuteHandArgb, p.dialSurfaceArgb)
            val badgeContrast = ClockPalettes.contrastRatio(p.minuteBadgeInkArgb, p.minuteBadgeBgArgb)

            assertTrue(
                "${theme.name} numeral contrast ($numeralContrast) must be >= 4.5",
                numeralContrast >= 4.5
            )
            assertTrue(
                "${theme.name} hour hand contrast ($hourHandContrast) must be >= 4.5",
                hourHandContrast >= 4.5
            )
            assertTrue(
                "${theme.name} minute hand contrast ($minuteHandContrast) must be >= 4.5",
                minuteHandContrast >= 4.5
            )
            assertTrue(
                "${theme.name} minute badge contrast ($badgeContrast) must be >= 4.5",
                badgeContrast >= 4.5
            )
        }
    }

    @Test
    fun toyboxLockedItems_meetWcag45To1Contrast() {
        val ratio = ClockPalettes.contrastRatio(
            ClockPalettes.TOYBOX_LOCKED_INK_ARGB,
            ClockPalettes.TOYBOX_LOCKED_BG_ARGB
        )
        assertTrue("Toybox locked text contrast ($ratio) must be >= 4.5", ratio >= 4.5)
    }

    @Test
    fun classicMonochromeHands_meetWcag45To1ContrastAcrossAllThemes() {
        for (theme in ClockTheme.entries) {
            val p = ClockPalettes.forTheme(theme)
            val monoHandContrast = ClockPalettes.contrastRatio(p.numeralInkArgb, p.dialSurfaceArgb)
            assertTrue(
                "${theme.name} Classic Classroom monochrome hands ($monoHandContrast) must be >= 4.5",
                monoHandContrast >= 4.5
            )
        }
    }
}
