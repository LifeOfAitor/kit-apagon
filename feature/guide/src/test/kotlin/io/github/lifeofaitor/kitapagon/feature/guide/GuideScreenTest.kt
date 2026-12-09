package io.github.lifeofaitor.kitapagon.feature.guide

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GuideScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val texts = GuideTexts(ApplicationProvider.getApplicationContext<Context>().assets)

    @Test
    fun listsTheTopicsUnderTheEmergencyNoticeWithWhatTheGuideDoesNotCover() {
        show()
        waitForText(FIRST_TOPIC)

        composeRule.onNodeWithText(EMERGENCY_NOTICE, substring = true).assertIsDisplayed()
        scrollTo(LAST_TOPIC).assertIsDisplayed()
        scrollTo("todavía no trata el agua del grifo").assertIsDisplayed()
        scrollTo("Textos comparados con sus fuentes el 29 de noviembre de 2026.").assertIsDisplayed()
    }

    @Test
    fun aTopicShowsItsLinesAndThenItsSourcesWithTheAttributionTheyAskFor() {
        show()
        waitForText(FIRST_TOPIC)
        scrollTo(FRIDGE_TOPIC).performClick()
        waitForText("Nunca pruebes un alimento")

        composeRule.onNodeWithText(EMERGENCY_NOTICE, substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Publicada el 29 de abril de 2025", substring = true).assertDoesNotExist()
        scrollTo("fuentes de este tema").performClick()
        scrollTo("Ocultar las fuentes").assertIsDisplayed()
        scrollTo("Publicada el 29 de abril de 2025").assertIsDisplayed()
        scrollTo("Información obtenida del Portal de la Junta de Andalucía").assertIsDisplayed()
        scrollTo("Es una fuente de Estados Unidos").assertIsDisplayed()
    }

    @Test
    fun backFromATopicReturnsToTheListOfTopics() {
        show()
        waitForText(FIRST_TOPIC)
        scrollTo(FRIDGE_TOPIC).performClick()
        waitForText("Nunca pruebes un alimento")

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        composeRule.onNodeWithText("Qué hacer en un apagón").assertIsDisplayed()
        composeRule.onNodeWithText(FIRST_TOPIC).assertIsDisplayed()
    }

    // Android closes the app to free memory and brings it back with the guide read again from the start.
    @Test
    fun theGuideComesBackWhereItWasLeft() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { GuideScreen(texts) }
        waitForText(FIRST_TOPIC)
        scrollTo(LAST_TOPIC)

        restoration.emulateSavedInstanceStateRestore()

        waitForText(LAST_TOPIC)
        composeRule.onNodeWithText(LAST_TOPIC).assertIsDisplayed()
    }

    // The call is on the home screen; the guide keeps the notice without the button (decision 0024).
    @Test
    fun theGuideRemindsOfThe112WithoutCallingFromIt() {
        show()
        waitForText(FIRST_TOPIC)

        composeRule.onNodeWithText(EMERGENCY_NOTICE, substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Llamar al 112").assertDoesNotExist()
    }

    private fun scrollTo(text: String): SemanticsNodeInteraction {
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(text, substring = true))
        return composeRule.onNodeWithText(text, substring = true)
    }

    // The guide is read away from the main thread, as a person sees "Cargando…" for a moment.
    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun show() {
        composeRule.setContent { GuideScreen(texts) }
    }

    private companion object {
        const val FIRST_TOPIC = "Prepárate antes del apagón"
        const val FRIDGE_TOPIC = "La nevera y el congelador"
        const val LAST_TOPIC = "Cuando vuelve la luz"
        const val EMERGENCY_NOTICE = "Esta app no sustituye al 112 ni a los avisos oficiales"
    }
}
