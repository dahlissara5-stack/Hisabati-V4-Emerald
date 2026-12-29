package com.example

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsSelected
import com.example.ui.components.SandooqiBottomNav
import com.example.ui.theme.SandooqiTheme
import com.example.ui.viewmodel.MainNavTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class Royal3BottomNavigationInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun allSevenThemesRenderEveryTabAndKeepNavigationAndQuickAddWorking() {
        val themeKeys = listOf(
            "royal_gold",
            "sapphire_cyan",
            "royal_silver",
            "plum_pink",
            "charcoal",
            "teal",
            "turquoise_coral"
        )
        val tabs = listOf(
            "home" to MainNavTab.HOME,
            "expenses" to MainNavTab.EXPENSES,
            "sewing" to MainNavTab.SEWING,
            "reports" to MainNavTab.REPORTS,
            "tools" to MainNavTab.TOOLS
        )
        val activeTheme = mutableStateOf(themeKeys.first())
        val selectedTab = mutableStateOf(MainNavTab.HOME)
        var quickAddClicks = 0

        composeRule.setContent {
            SandooqiTheme(
                darkTheme = true,
                themeStyle = activeTheme.value
            ) {
                SandooqiBottomNav(
                    selectedTab = selectedTab.value,
                    onSelectTab = { selectedTab.value = it },
                    familyEntryOnlyMode = false,
                    language = "ar",
                    onQuickAdd = { quickAddClicks++ }
                )
            }
        }

        themeKeys.forEach { themeKey ->
            composeRule.runOnIdle {
                activeTheme.value = themeKey
                selectedTab.value = MainNavTab.HOME
            }
            composeRule.waitForIdle()

            tabs.forEach { (route, expectedTab) ->
                val node = composeRule.onNodeWithTag("nav_tab_$route")
                node.performClick()
                composeRule.runOnIdle {
                    assertEquals(
                        "Theme $themeKey should select $expectedTab",
                        expectedTab,
                        selectedTab.value
                    )
                }
            }

            val quickAdd = composeRule.onNodeWithTag("nav_quick_add_button")
            quickAdd.performClick()
            composeRule.runOnIdle {
                assertEquals(
                    "Quick add should work once for theme $themeKey",
                    themeKeys.indexOf(themeKey) + 1,
                    quickAddClicks
                )
            }
        }
    }

    @Test
    fun allSevenThemesMeasureTheDockAtTheirDesignedHeight() {
        val themeHeightsDp = linkedMapOf(
            "royal_gold" to 76,
            "sapphire_cyan" to 74,
            "royal_silver" to 72,
            "plum_pink" to 78,
            "charcoal" to 70,
            "teal" to 74,
            "turquoise_coral" to 78
        )
        val activeTheme = mutableStateOf(themeHeightsDp.keys.first())
        var measuredDockHeightPx = 0

        composeRule.setContent {
            SandooqiTheme(darkTheme = true, themeStyle = activeTheme.value) {
                SandooqiBottomNav(
                    selectedTab = MainNavTab.HOME,
                    onSelectTab = {},
                    familyEntryOnlyMode = false,
                    language = "ar",
                    modifier = Modifier.onGloballyPositioned {
                        measuredDockHeightPx = it.size.height
                    }
                )
            }
        }

        themeHeightsDp.forEach { (themeKey, expectedHeightDp) ->
            composeRule.runOnIdle { activeTheme.value = themeKey }
            composeRule.waitForIdle()
            val expectedPx = with(composeRule.density) { expectedHeightDp.dp.roundToPx() }
            composeRule.runOnIdle {
                assertTrue(
                    "Dock height for " + themeKey + " should match " + expectedHeightDp + "dp; measured=" + measuredDockHeightPx + "px",
                    kotlin.math.abs(measuredDockHeightPx - expectedPx) <= 1
                )
            }
        }
    }


    @Test
    fun compactWidthKeepsAllNavigationTabsAndQuickAddUsableAcrossAllSevenThemes() {
        val themeKeys = listOf(
            "royal_gold",
            "sapphire_cyan",
            "royal_silver",
            "plum_pink",
            "charcoal",
            "teal",
            "turquoise_coral"
        )
        val tabs = listOf(
            "home" to MainNavTab.HOME,
            "expenses" to MainNavTab.EXPENSES,
            "sewing" to MainNavTab.SEWING,
            "reports" to MainNavTab.REPORTS,
            "tools" to MainNavTab.TOOLS
        )
        val activeTheme = mutableStateOf(themeKeys.first())
        val selectedTab = mutableStateOf(MainNavTab.HOME)
        var quickAddClicks = 0

        composeRule.setContent {
            SandooqiTheme(darkTheme = true, themeStyle = activeTheme.value) {
                Box(Modifier.width(320.dp)) {
                    SandooqiBottomNav(
                        selectedTab = selectedTab.value,
                        onSelectTab = { selectedTab.value = it },
                        familyEntryOnlyMode = false,
                        language = "ar",
                        onQuickAdd = { quickAddClicks++ }
                    )
                }
            }
        }

        themeKeys.forEach { themeKey ->
            composeRule.runOnIdle {
                activeTheme.value = themeKey
                selectedTab.value = MainNavTab.HOME
            }
            composeRule.waitForIdle()

            tabs.forEach { (route, expectedTab) ->
                composeRule.onNodeWithTag("nav_tab_$route").performClick()
                composeRule.runOnIdle {
                    assertEquals(
                        "Compact 320dp layout should select $expectedTab for theme $themeKey",
                        expectedTab,
                        selectedTab.value
                    )
                }
            }

            composeRule.onNodeWithTag("nav_quick_add_button").performClick()
            composeRule.runOnIdle {
                assertEquals(
                    "Compact 320dp quick add should work for theme $themeKey",
                    themeKeys.indexOf(themeKey) + 1,
                    quickAddClicks
                )
            }
        }
    }

    @Test
    fun lightModeKeepsAllSevenThemeNavigationControlsUsable() {
        val themeKeys = listOf(
            "royal_gold",
            "sapphire_cyan",
            "royal_silver",
            "plum_pink",
            "charcoal",
            "teal",
            "turquoise_coral"
        )
        val tabs = listOf(
            "home" to MainNavTab.HOME,
            "expenses" to MainNavTab.EXPENSES,
            "sewing" to MainNavTab.SEWING,
            "reports" to MainNavTab.REPORTS,
            "tools" to MainNavTab.TOOLS
        )
        val activeTheme = mutableStateOf(themeKeys.first())
        val selectedTab = mutableStateOf(MainNavTab.HOME)
        var quickAddClicks = 0

        composeRule.setContent {
            SandooqiTheme(darkTheme = false, themeStyle = activeTheme.value) {
                SandooqiBottomNav(
                    selectedTab = selectedTab.value,
                    onSelectTab = { selectedTab.value = it },
                    familyEntryOnlyMode = false,
                    language = "ar",
                    onQuickAdd = { quickAddClicks++ }
                )
            }
        }

        themeKeys.forEachIndexed { index, themeKey ->
            composeRule.runOnIdle {
                activeTheme.value = themeKey
                selectedTab.value = MainNavTab.HOME
            }
            composeRule.waitForIdle()

            tabs.forEach { (route, expectedTab) ->
                composeRule.onNodeWithTag("nav_tab_$route").performClick()
                composeRule.runOnIdle {
                    assertEquals(
                        "Light mode should select $expectedTab for theme $themeKey",
                        expectedTab,
                        selectedTab.value
                    )
                }
            }

            composeRule.onNodeWithTag("nav_quick_add_button").performClick()
            composeRule.runOnIdle {
                assertEquals(
                    "Light mode quick add should work for theme $themeKey",
                    index + 1,
                    quickAddClicks
                )
            }
        }
    }

    @Test
    fun familyEntryModeKeepsFinanceTabUsableAcrossAllSevenThemes() {
        val themeKeys = listOf(
            "royal_gold",
            "sapphire_cyan",
            "royal_silver",
            "plum_pink",
            "charcoal",
            "teal",
            "turquoise_coral"
        )
        val activeTheme = mutableStateOf(themeKeys.first())
        val selectedTab = mutableStateOf(MainNavTab.HOME)

        composeRule.setContent {
            SandooqiTheme(
                darkTheme = true,
                themeStyle = activeTheme.value
            ) {
                SandooqiBottomNav(
                    selectedTab = selectedTab.value,
                    onSelectTab = { selectedTab.value = it },
                    familyEntryOnlyMode = true,
                    language = "ar"
                )
            }
        }

        themeKeys.forEach { themeKey ->
            composeRule.runOnIdle {
                activeTheme.value = themeKey
                selectedTab.value = MainNavTab.HOME
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("nav_tab_expenses").performClick()
            composeRule.runOnIdle {
                assertEquals(
                    "Family entry mode should select Finance for theme $themeKey",
                    MainNavTab.EXPENSES,
                    selectedTab.value
                )
            }
        }
    }

    @Test
    fun navigationTabsAndQuickAddExposeAccessibleDescriptionsAcrossAllThemes() {
        val themeKeys = listOf(
            "royal_gold",
            "sapphire_cyan",
            "royal_silver",
            "plum_pink",
            "charcoal",
            "teal",
            "turquoise_coral"
        )
        val labels = listOf("الرئيسية", "المالية", "الطلبات", "التقارير", "الإعدادات")
        val activeTheme = mutableStateOf(themeKeys.first())
        val selectedTab = mutableStateOf(MainNavTab.HOME)
        var quickAddClicks = 0

        composeRule.setContent {
            SandooqiTheme(darkTheme = true, themeStyle = activeTheme.value) {
                SandooqiBottomNav(
                    selectedTab = selectedTab.value,
                    onSelectTab = { selectedTab.value = it },
                    familyEntryOnlyMode = false,
                    language = "ar",
                    onQuickAdd = { quickAddClicks++ }
                )
            }
        }

        themeKeys.forEachIndexed { index, themeKey ->
            composeRule.runOnIdle {
                activeTheme.value = themeKey
                selectedTab.value = MainNavTab.HOME
            }
            composeRule.waitForIdle()

            labels.forEach { label ->
                val tab = composeRule.onNodeWithContentDescription(label)
                tab.performClick()
                tab.assertIsSelected()
            }
            composeRule.onNodeWithContentDescription("إضافة").performClick()
            composeRule.runOnIdle {
                assertEquals(
                    "Accessible quick add should work for theme $themeKey",
                    index + 1,
                    quickAddClicks
                )
            }
        }
    }


    @Test
    fun rightToLeftLayoutKeepsNavigationAndQuickAddUsableAcrossAllThemes() {
        val themeKeys = listOf(
            "royal_gold",
            "sapphire_cyan",
            "royal_silver",
            "plum_pink",
            "charcoal",
            "teal",
            "turquoise_coral"
        )
        val tabs = listOf(
            "home" to MainNavTab.HOME,
            "expenses" to MainNavTab.EXPENSES,
            "sewing" to MainNavTab.SEWING,
            "reports" to MainNavTab.REPORTS,
            "tools" to MainNavTab.TOOLS
        )
        val activeTheme = mutableStateOf(themeKeys.first())
        val selectedTab = mutableStateOf(MainNavTab.HOME)
        var quickAddClicks = 0

        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SandooqiTheme(darkTheme = true, themeStyle = activeTheme.value) {
                    SandooqiBottomNav(
                        selectedTab = selectedTab.value,
                        onSelectTab = { selectedTab.value = it },
                        familyEntryOnlyMode = false,
                        language = "ar",
                        onQuickAdd = { quickAddClicks++ }
                    )
                }
            }
        }

        themeKeys.forEachIndexed { index, themeKey ->
            composeRule.runOnIdle {
                activeTheme.value = themeKey
                selectedTab.value = MainNavTab.HOME
            }
            composeRule.waitForIdle()

            tabs.forEach { (route, expectedTab) ->
                composeRule.onNodeWithTag("nav_tab_$route").performClick()
                composeRule.runOnIdle {
                    assertEquals(
                        "RTL layout should select $expectedTab for theme $themeKey",
                        expectedTab,
                        selectedTab.value
                    )
                }
            }

            composeRule.onNodeWithTag("nav_quick_add_button").performClick()
            composeRule.runOnIdle {
                assertEquals(
                    "RTL quick add should work for theme $themeKey",
                    index + 1,
                    quickAddClicks
                )
            }
        }
    }

}
