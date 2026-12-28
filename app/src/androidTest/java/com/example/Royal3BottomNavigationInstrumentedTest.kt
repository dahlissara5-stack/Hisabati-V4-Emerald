package com.example

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.ui.components.SandooqiBottomNav
import com.example.ui.theme.SandooqiTheme
import com.example.ui.viewmodel.MainNavTab
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class Royal3BottomNavigationInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun allSevenThemesRenderNavigationAndKeepTabAndQuickAddActionsWorking() {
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

            listOf("home", "expenses", "sewing", "reports", "tools").forEach { route ->
                composeRule.onNodeWithTag("nav_tab_$route").assertExists()
            }
            composeRule.onNodeWithTag("nav_quick_add_button").assertExists()
        }

        composeRule.onNodeWithTag("nav_tab_tools").performClick()
        composeRule.runOnIdle {
            assertEquals(MainNavTab.TOOLS, selectedTab.value)
        }

        composeRule.onNodeWithTag("nav_quick_add_button").performClick()
        composeRule.runOnIdle {
            assertEquals(1, quickAddClicks)
        }
    }
}
