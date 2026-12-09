package io.github.lifeofaitor.kitapagon.app.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KitApagonNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun startsOnTheHomeScreen() {
        showNavigation()

        composeRule.onNodeWithText(HOME_TEXT).assertIsDisplayed()
    }

    @Test
    fun opensTheMapFromTheHomeScreen() {
        showNavigation()

        composeRule.onNodeWithText(OPEN_MAP_TEXT).performClick()

        composeRule.onNodeWithText(MAP_TEXT).assertIsDisplayed()
    }

    @Test
    fun theBackButtonReturnsFromTheMapToTheHomeScreen() {
        showNavigation()
        composeRule.onNodeWithText(OPEN_MAP_TEXT).performClick()
        // The map screen registers its back handler when it is composed; a person cannot press back
        // faster than that, so the test waits for the screen to settle first.
        composeRule.waitForIdle()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        composeRule.onNodeWithText(HOME_TEXT).assertIsDisplayed()
    }

    @Test
    fun choosingAMunicipalityFromTheMapReturnsToTheMapOnceInstalled() {
        showNavigation()
        composeRule.onNodeWithText(OPEN_MAP_TEXT).performClick()
        composeRule.onNodeWithText(CHOOSE_TEXT).performClick()
        composeRule.onNodeWithText(CHOOSE_SCREEN_TEXT).assertIsDisplayed()

        composeRule.onNodeWithText(INSTALLED_TEXT).performClick()

        composeRule.onNodeWithText(MAP_TEXT).assertIsDisplayed()
    }

    @Test
    fun aMunicipalityAddedFromTheListReturnsToTheMapOnceInstalled() {
        showNavigation()
        composeRule.onNodeWithText(OPEN_MAP_TEXT).performClick()
        composeRule.onNodeWithText(MY_MUNICIPALITIES_TEXT).performClick()
        composeRule.onNodeWithText(ADD_TEXT).performClick()

        composeRule.onNodeWithText(INSTALLED_TEXT).performClick()

        composeRule.onNodeWithText(MAP_TEXT).assertIsDisplayed()
    }

    @Test
    fun choosingWhichMunicipalityToShowReturnsToTheMap() {
        showNavigation()
        composeRule.onNodeWithText(OPEN_MAP_TEXT).performClick()
        composeRule.onNodeWithText(MY_MUNICIPALITIES_TEXT).performClick()
        composeRule.onNodeWithText(MY_MUNICIPALITIES_SCREEN_TEXT).assertIsDisplayed()

        composeRule.onNodeWithText(SHOW_TEXT).performClick()

        composeRule.onNodeWithText(MAP_TEXT).assertIsDisplayed()
    }

    @Test
    fun opensAboutFromTheHomeScreenAndBackReturnsHome() {
        showNavigation()
        composeRule.onNodeWithText(OPEN_ABOUT_TEXT).performClick()
        composeRule.onNodeWithText(ABOUT_TEXT).assertIsDisplayed()
        composeRule.waitForIdle()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        composeRule.onNodeWithText(HOME_TEXT).assertIsDisplayed()
    }

    @Test
    fun opensTheGuideFromTheHomeScreenAndBackReturnsHome() {
        showNavigation()
        composeRule.onNodeWithText(OPEN_GUIDE_TEXT).performClick()
        composeRule.onNodeWithText(GUIDE_TEXT).assertIsDisplayed()
        composeRule.waitForIdle()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        composeRule.onNodeWithText(HOME_TEXT).assertIsDisplayed()
    }

    @Test
    fun opensTheBatteryTipsFromTheHomeScreenAndBackReturnsHome() {
        showNavigation()
        composeRule.onNodeWithText(OPEN_BATTERY_TIPS_TEXT).performClick()
        composeRule.onNodeWithText(BATTERY_TIPS_TEXT).assertIsDisplayed()
        composeRule.waitForIdle()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        composeRule.onNodeWithText(HOME_TEXT).assertIsDisplayed()
    }

    @Test
    fun opensTheWikipediaFromTheHomeScreenAndBackReturnsHome() {
        showNavigation()
        composeRule.onNodeWithText(OPEN_WIKIPEDIA_TEXT).performClick()
        composeRule.onNodeWithText(WIKIPEDIA_TEXT).assertIsDisplayed()
        composeRule.waitForIdle()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        composeRule.onNodeWithText(HOME_TEXT).assertIsDisplayed()
    }

    @Test
    fun opensMessagesNearbyFromTheHomeScreenAndBackReturnsHome() {
        showNavigation()
        composeRule.onNodeWithText(OPEN_MESH_TEXT).performClick()
        composeRule.onNodeWithText(MESH_TEXT).assertIsDisplayed()
        composeRule.waitForIdle()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        composeRule.onNodeWithText(HOME_TEXT).assertIsDisplayed()
    }

    @Test
    fun opensTheUpdatesFromTheHomeScreenAndBackReturnsHome() {
        showNavigation()
        composeRule.onNodeWithText(OPEN_UPDATES_TEXT).performClick()
        composeRule.onNodeWithText(UPDATES_TEXT).assertIsDisplayed()
        composeRule.waitForIdle()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        composeRule.onNodeWithText(HOME_TEXT).assertIsDisplayed()
    }

    private fun showNavigation() {
        composeRule.setContent { KitApagonNavigation(fakeScreens()) }
    }

    private fun fakeScreens() =
        AppScreens(
            home = { navigation ->
                FakeScreen(
                    HOME_TEXT,
                    OPEN_MAP_TEXT to navigation.onOpenMap,
                    OPEN_GUIDE_TEXT to navigation.reading.onOpenGuide,
                    OPEN_BATTERY_TIPS_TEXT to navigation.reading.onOpenBatteryTips,
                    OPEN_MESH_TEXT to navigation.onOpenMesh,
                    OPEN_WIKIPEDIA_TEXT to navigation.reading.onOpenWikipedia,
                    OPEN_UPDATES_TEXT to navigation.onOpenUpdates,
                    OPEN_ABOUT_TEXT to navigation.onOpenAbout,
                )
            },
            map = { navigation ->
                FakeScreen(
                    MAP_TEXT,
                    CHOOSE_TEXT to navigation.onChooseMunicipality,
                    MY_MUNICIPALITIES_TEXT to navigation.onOpenMunicipalities,
                )
            },
            municipalities = fakeMunicipalityScreens(),
            reading = fakeReadingScreens(),
            mesh = { FakeScreen(MESH_TEXT) },
            support = SupportScreens(updates = { FakeScreen(UPDATES_TEXT) }, about = { FakeScreen(ABOUT_TEXT) }),
        )

    private fun fakeReadingScreens() =
        ReadingScreens(
            guide = { FakeScreen(GUIDE_TEXT) },
            batteryTips = { FakeScreen(BATTERY_TIPS_TEXT) },
            wikipedia = { FakeScreen(WIKIPEDIA_TEXT) },
        )

    private fun fakeMunicipalityScreens() =
        MunicipalityScreens(
            choose = { onInstalled -> FakeScreen(CHOOSE_SCREEN_TEXT, INSTALLED_TEXT to onInstalled) },
            mine = { navigation ->
                FakeScreen(
                    MY_MUNICIPALITIES_SCREEN_TEXT,
                    ADD_TEXT to navigation.onAddMunicipality,
                    SHOW_TEXT to navigation.onShown,
                )
            },
        )

    // A screen with its name and one button for each place it can go.
    @Composable
    private fun FakeScreen(
        name: String,
        vararg buttons: Pair<String, () -> Unit>,
    ) {
        Column {
            Text(name)
            buttons.forEach { (label, onClick) -> Button(onClick = onClick) { Text(label) } }
        }
    }

    private companion object {
        const val HOME_TEXT = "fake home"
        const val OPEN_UPDATES_TEXT = "open updates"
        const val UPDATES_TEXT = "fake updates"
        const val OPEN_ABOUT_TEXT = "open about"
        const val ABOUT_TEXT = "fake about"
        const val OPEN_GUIDE_TEXT = "open guide"
        const val GUIDE_TEXT = "fake guide"
        const val OPEN_BATTERY_TIPS_TEXT = "open battery tips"
        const val BATTERY_TIPS_TEXT = "fake battery tips"
        const val OPEN_MESH_TEXT = "open mesh"
        const val MESH_TEXT = "fake mesh"
        const val OPEN_WIKIPEDIA_TEXT = "open wikipedia"
        const val WIKIPEDIA_TEXT = "fake wikipedia"
        const val OPEN_MAP_TEXT = "open map"
        const val MAP_TEXT = "fake map"
        const val CHOOSE_TEXT = "choose municipality"
        const val CHOOSE_SCREEN_TEXT = "fake choose municipality"
        const val INSTALLED_TEXT = "installed"
        const val MY_MUNICIPALITIES_TEXT = "my municipalities"
        const val MY_MUNICIPALITIES_SCREEN_TEXT = "fake my municipalities"
        const val ADD_TEXT = "add municipality"
        const val SHOW_TEXT = "show municipality"
    }
}
