package io.github.lifeofaitor.kitapagon.feature.guide

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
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

        composeRule.onNodeWithText("Llamar al 112").assertIsDisplayed()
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

        composeRule.onNodeWithText("Llamar al 112").assertIsDisplayed()
        scrollTo("Fuentes de este tema").assertIsDisplayed()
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

    @Test
    fun theEmergencyNoticeCallsAndSaysHowToCallWhenTheDeviceCannot() {
        var callRequests = 0
        show(isDialerUnavailable = true) { callRequests++ }

        composeRule.onNodeWithText("Llamar al 112").performClick()

        assertEquals(1, callRequests)
        composeRule.onNodeWithText("no puede abrir el teléfono", substring = true).assertIsDisplayed()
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

    private fun show(
        isDialerUnavailable: Boolean = false,
        onCallEmergencyNumber: () -> Unit = {},
    ) {
        composeRule.setContent { GuideScreen(texts, isDialerUnavailable, onCallEmergencyNumber) }
    }

    private companion object {
        const val FIRST_TOPIC = "Prepárate antes del apagón"
        const val FRIDGE_TOPIC = "La nevera y el congelador"
        const val LAST_TOPIC = "Cuando vuelve la luz"
    }
}
