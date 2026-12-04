package io.github.lifeofaitor.kitapagon.core.ui.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.ui.theme.KitApagonTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NoticeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsItsText() {
        composeRule.setContent { KitApagonTheme { Notice("No es una fuente oficial.", NoticeKind.WARNING) } }

        composeRule.onNodeWithText("No es una fuente oficial.").assertIsDisplayed()
    }

    // The red stays for the 112: a warning never looks like an emergency, and dark mode keeps pure black
    // (decision 0024).
    @Test
    fun aWarningIsNotInTheColourOfTheEmergencies() {
        var warning = Color.Unspecified
        var emergency = Color.Unspecified
        var background = Color.Unspecified
        composeRule.setContent {
            KitApagonTheme(useDarkTheme = true) {
                warning = MaterialTheme.colorScheme.tertiaryContainer
                emergency = MaterialTheme.colorScheme.errorContainer
                background = MaterialTheme.colorScheme.background
            }
        }

        assertNotEquals(emergency, warning)
        assertEquals(Color.Black, background)
    }
}
