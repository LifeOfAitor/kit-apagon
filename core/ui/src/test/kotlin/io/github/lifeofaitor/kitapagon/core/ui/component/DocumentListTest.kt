package io.github.lifeofaitor.kitapagon.core.ui.component

import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DocumentListTest {
    @get:Rule
    val composeRule = createComposeRule()

    // Android closes the app to free memory and brings it back with the text read again from the start.
    @Test
    fun aLongTextComesBackWhereItWasLeftOnceItIsReadAgain() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { LongText() }
        waitForText(FIRST_LINE)
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(LAST_LINE))

        restoration.emulateSavedInstanceStateRestore()

        waitForText(LAST_LINE)
        composeRule.onNodeWithText(LAST_LINE).assertIsDisplayed()
    }

    @Composable
    private fun LongText() {
        val lines by rememberLoaded { (1..LINE_COUNT).map { "Línea $it" } }
        DocumentList(lines) {
            loadedItems(lines) { loaded -> items(loaded) { Text(it) } }
        }
    }

    // The text is read away from the main thread, as a person sees "Cargando…" for a moment.
    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val LINE_COUNT = 200
        const val FIRST_LINE = "Línea 1"
        const val LAST_LINE = "Línea 200"
    }
}
