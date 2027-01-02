package com.example

import com.example.ui.theme.SandooqiDesignProfiles
import com.example.ui.theme.SandooqiPalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SandooqiThemeCompatibilityTest {
    @Test
    fun exactlySevenModernThemePalettesAreSelectable() {
        assertEquals(
            setOf("royal_gold", "sapphire_cyan", "royal_silver", "plum_pink", "charcoal", "teal", "turquoise_coral"),
            SandooqiPalettes.all.map { it.key }.toSet()
        )
        assertEquals(7, SandooqiPalettes.all.size)
    }

    @Test
    fun legacyPaletteKeysKeepTheirOriginalPaletteIdentity() {
        assertEquals("emerald", SandooqiPalettes.resolve("emerald").key)
        assertEquals("navy", SandooqiPalettes.resolve("navy").key)
        assertEquals("burgundy_gold", SandooqiPalettes.resolve("burgundy_gold").key)
        assertEquals("sunset_orange", SandooqiPalettes.resolve("sunset_orange").key)
        assertEquals("violet", SandooqiPalettes.resolve("violet").key)
        assertEquals("legacy_gold_charcoal", SandooqiPalettes.resolve("legacy_gold_charcoal").key)
    }

    @Test
    fun currentlySelectedLegacyPaletteRemainsVisibleInSettings() {
        val displayed = SandooqiPalettes.forSettings("navy")
        assertTrue(displayed.any { it.key == "navy" })
        assertEquals(8, displayed.size)
    }

    @Test
    fun legacyGoldCharcoalUsesItsAssignedLegacyGeometry() {
        assertEquals(
            SandooqiDesignProfiles.resolve("royal_gold").navHeight,
            SandooqiDesignProfiles.resolve("legacy_gold_charcoal").navHeight
        )
        assertEquals(
            SandooqiDesignProfiles.resolve("royal_gold").cardShape,
            SandooqiDesignProfiles.resolve("legacy_gold_charcoal").cardShape
        )
    }
}
