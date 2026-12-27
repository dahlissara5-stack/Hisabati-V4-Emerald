package com.example

import com.example.ui.theme.SandooqiPalettes
import com.example.ui.theme.resolveSandooqiVisualIdentity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Royal3ThemeIdentityTest {
    @Test
    fun selectablePalettes_containsFourteenUniqueKeys() {
        assertEquals(14, SandooqiPalettes.all.size)
        assertEquals(14, SandooqiPalettes.all.map { it.key }.distinct().size)
    }

    @Test
    fun everySelectablePalette_hasItsOwnVisualIdentity() {
        val identities = SandooqiPalettes.all.map {
            resolveSandooqiVisualIdentity(it.key)
        }
        assertEquals(14, identities.distinct().size)
        assertTrue(identities.all { it.cardRadius > 0 && it.buttonRadius > 0 })
    }
}
