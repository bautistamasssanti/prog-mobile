package com.example.motorsportstats

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.motorsportstats.navigation.BottomBar
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class BottomBarTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private lateinit var nav: NavHostController

    @Before fun setUp() = rule.setContent {
        nav = rememberNavController()
        Column {
            BottomBar(nav)
            NavHost(nav, startDestination = "Home") {
                listOf("Home", "Seasons", "User", "Driver", "Season").forEach { route ->
                    composable(route) { Text("screen $route") }
                }
            }
        }
    }

    private fun tab(name: String) = rule.onNode(hasText(name) and hasClickAction())
    private fun open(route: String) = rule.runOnUiThread { nav.navigate(route) }
    private fun back() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
    private fun assertScreen(route: String) = rule.onNodeWithText("screen $route").assertExists()

    @Test fun anotherTabIsShownAsItWasLeft() {
        tab("Seasons").performClick()
        open("Season")
        tab("User").performClick()
        tab("Seasons").performClick()
        assertScreen("Season")
    }

    @Test fun homeIsShownAsItWasLeft() {
        tab("Seasons").performClick()
        tab("Home").performClick()
        assertScreen("Home")
        open("Driver")
        tab("Seasons").performClick()
        assertScreen("Seasons")
        tab("Home").performClick()
        assertScreen("Driver")
    }

    @Test fun currentTabGoesToItsMainScreen() {
        open("Driver")
        tab("Home").performClick()
        assertScreen("Home")
        tab("Seasons").performClick()
        open("Season")
        tab("Seasons").performClick()
        assertScreen("Seasons")
    }

    @Test fun backGoesToHomeAndSelectsIt() {
        tab("Seasons").performClick()
        tab("User").performClick()
        back()
        assertScreen("Home")
        tab("Home").assertIsSelected()
    }
}
