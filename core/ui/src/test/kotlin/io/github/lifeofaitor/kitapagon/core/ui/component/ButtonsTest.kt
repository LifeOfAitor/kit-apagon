package io.github.lifeofaitor.kitapagon.core.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ButtonsTest {
    @get:Rule
    val composeRule = createComposeRule()

    // Android 8 does not enforce the minimum size by itself.
    @Test
    fun everyButtonIsLargeEnoughAndDoesItsAction() {
        val touched = mutableListOf<String>()
        composeRule.setContent {
            Column {
                PrimaryButton("Descargar", onClick = { touched += "Descargar" })
                SecondaryButton("Elegir otro", onClick = { touched += "Elegir otro" })
                QuietButton("Borrar", onClick = { touched += "Borrar" }, isDestructive = true)
            }
        }

        val buttons = listOf("Descargar", "Elegir otro", "Borrar")
        buttons.forEach {
            composeRule.onNodeWithText(it).assertHeightIsAtLeast(TouchTargets.minimum).performClick()
        }

        assertEquals(buttons, touched)
    }

    @Test
    fun aDisabledButtonDoesNothing() {
        var touched = 0
        composeRule.setContent { PrimaryButton("Encender", onClick = { touched++ }, enabled = false) }

        composeRule.onNodeWithText("Encender").assertIsNotEnabled().performClick()

        assertEquals(0, touched)
    }
}
