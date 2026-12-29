package com.example

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.fetchSemanticsNode
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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
    fun allSevenThemesKeepNavigationControlsInsideTheDock() {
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
        composeRule.setContent {
            SandooqiTheme(darkTheme = true, themeStyle = activeTheme.value) {
                SandooqiBottomNav(
                    selectedTab = MainNavTab.HOME,
                    onSelectTab = {},
                    familyEntryOnlyMode = false,
                    language = "ar"
                )
            }
        }

        val tabs = listOf("home", "expenses", "sewing", "reports", "tools")
        themeKeys.forEach { themeKey ->
            composeRule.runOnIdle { activeTheme.value = themeKey }
            composeRule.waitForIdle()
            val dock = composeRule.onNodeWithTag("nav_bottom_dock")
                .fetchSemanticsNode().boundsInRoot
            val root = composeRule.onRoot().fetchSemanticsNode().boundsInRoot

            assertTrue("Dock must have a positive size for $themeKey", dock.width > 0f && dock.height > 0f)
            tabs.forEach { route ->
                val bounds = composeRule.onNodeWithTag("nav_tab_$route")
                    .fetchSemanticsNode().boundsInRoot
                assertTrue("$themeKey $route must fit horizontally inside dock", bounds.left >= dock.left && bounds.right <= dock.right)
                assertTrue("$themeKey $route must fit vertically inside dock", bounds.top >= dock.top && bounds.bottom <= dock.bottom)
                assertTrue("$themeKey $route must stay inside the app root", bounds.left >= root.left && bounds.right <= root.right)
            }
            val addBounds = composeRule.onNodeWithTag("nav_quick_add_button")
                .fetchSemanticsNode().boundsInRoot
            assertTrue("$themeKey quick add must fit inside dock", addBounds.left >= dock.left && addBounds.right <= dock.right && addBounds.top >= dock.top && addBounds.bottom <= dock.bottom)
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
}
