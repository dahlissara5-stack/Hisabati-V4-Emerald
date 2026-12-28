package com.example

import com.example.ui.theme.SandooqiPalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class Royal3NavigationThemePaletteTest {

    @Test
    fun sevenNavigationThemesResolveToSevenIndependentAppPalettes() {
        val expectedKeys = listOf(
            "royal_gold",
            "sapphire_cyan",
            "royal_silver",
            "plum_pink",
            "charcoal",
            "teal",
            "turquoise_coral"
        )

        assertEquals(expectedKeys, SandooqiPalettes.all.map { it.key })
        assertEquals(expectedKeys.size, SandooqiPalettes.all.map { it.key }.distinct().size)

        expectedKeys.forEach { key ->
            assertEquals("Theme key must resolve to its own palette: $key", key, SandooqiPalettes.resolve(key).key)
        }
    }

    @Test
    fun eachNavigationThemeHasItsOwnDarkSurfaceAndAccentIdentity() {
        val keys = SandooqiPalettes.all.map { it.key }
        val darkBackgrounds = keys.map { SandooqiPalettes.background(it, dark = true) }
        val darkSurfaces = keys.map { SandooqiPalettes.surface(it, dark = true) }
        val darkOutlines = keys.map { SandooqiPalettes.outline(it, dark = true) }
        val darkPrimaryAccents = SandooqiPalettes.all.map { it.darkPrimary }

        assertEquals(keys.size, darkBackgrounds.distinct().size)
        assertEquals(keys.size, darkSurfaces.distinct().size)
        assertEquals(keys.size, darkOutlines.distinct().size)
        assertEquals(keys.size, darkPrimaryAccents.distinct().size)

        // Legacy saved keys must remain readable without becoming selectable themes.
        assertNotEquals("emerald", SandooqiPalettes.resolve("emerald").key)
        assertNotEquals("navy", SandooqiPalettes.resolve("navy").key)
    }
}
