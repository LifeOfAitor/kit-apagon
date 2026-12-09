package io.github.lifeofaitor.kitapagon.feature.guide

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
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

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("El modo avión"))
        composeRule.onNodeWithText("El modo avión").assertIsDisplayed()
    }

    private fun showTips() {
        val texts = GuideTexts(ApplicationProvider.getApplicationContext<Context>().assets)
        composeRule.setContent { BatteryTipsScreen(texts) }
    }
}
