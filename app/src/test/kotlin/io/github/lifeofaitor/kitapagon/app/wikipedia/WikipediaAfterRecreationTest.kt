package io.github.lifeofaitor.kitapagon.app.wikipedia

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.app.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The essential Wikipedia keeps its article when Android makes the activity again, as when the phone turns. The view
 * model also takes the state Android keeps for the screen, which brings the article back after Android closes the app
 * to free memory; a screen without that state would close the app here.
 */
@RunWith(AndroidJUnit4::class)
class WikipediaAfterRecreationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun theArticleBeingReadStaysWhenTheActivityIsMadeAgain() {
        composeRule.onNodeWithText("Wikipedia esencial").performScrollTo().performClick()
        waitFor { composeRule.onNode(hasSetTextAction()).assertExists() }
        composeRule.onNode(hasSetTextAction()).performTextInput("hipoterm")
        waitFor { composeRule.onNodeWithText("Hipotermia").assertExists() }
        composeRule.onNodeWithText("Hipotermia").performClick()
        waitFor { composeRule.onNodeWithText("Volver a la búsqueda").assertExists() }

        composeRule.activityRule.scenario.recreate()

        waitFor { composeRule.onNodeWithText("Volver a la búsqueda").assertExists() }
    }

    private fun waitFor(check: () -> Unit) = composeRule.waitUntil(TIMEOUT_MILLIS) { runCatching(check).isSuccess }

    private companion object {
        const val TIMEOUT_MILLIS = 10_000L
    }
}
