package io.github.lifeofaitor.kitapagon.feature.guide

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.language.AppLanguage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BatteryTipsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsTheTipsWithTheNoticeThatTheyAreNotOfficial() {
        showTips()

        composeRule.onNodeWithText("Ahorrar batería del móvil").assertIsDisplayed()
        composeRule.onNodeWithText("No vienen de una fuente oficial", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Esta app no sustituye al 112", substring = true).assertIsDisplayed()
    }

    @Test
    fun explainsWhyTheAirplaneModeIsNotATipToSaveBattery() {
        showTips()

        waitForText(BEFORE_THE_BLACKOUT)
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(AIRPLANE_MODE))
        composeRule.onNodeWithText(AIRPLANE_MODE).assertIsDisplayed()
    }

    // Android closes the app to free memory and brings it back with the tips read again from the start.
    @Test
    fun theTipsComeBackWhereTheyWereLeft() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { BatteryTipsScreen(texts()) }
        waitForText(BEFORE_THE_BLACKOUT)
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(AIRPLANE_MODE))

        restoration.emulateSavedInstanceStateRestore()

        waitForText(AIRPLANE_MODE)
        composeRule.onNodeWithText(AIRPLANE_MODE).assertIsDisplayed()
    }

    // The tips are read away from the main thread, as a person sees "Cargando…" for a moment.
    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun texts() = GuideTexts(ApplicationProvider.getApplicationContext<Context>().assets, AppLanguage.SPANISH)

    private fun showTips() {
        val texts = texts()
        composeRule.setContent { BatteryTipsScreen(texts) }
    }

    private companion object {
        const val BEFORE_THE_BLACKOUT = "Antes del apagón"
        const val AIRPLANE_MODE = "El modo avión"
    }
}
