package com.ticktocksky.app

import com.ticktocksky.app.model.ClockTheme
import com.ticktocksky.app.ui.theme.ClockPalettes
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies Priya Nair's non-negotiable >= 4.5:1 WCAG figure-ground contrast requirement
 * across EVERY Clocksmith dial theme.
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
}
