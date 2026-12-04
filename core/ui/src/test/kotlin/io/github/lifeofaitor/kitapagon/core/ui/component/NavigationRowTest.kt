package io.github.lifeofaitor.kitapagon.core.ui.component

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.ui.R
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationRowTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun saysWhereItLeadsAndWhatIsThereAndOpensItWhenTouched() {
        var opened = 0
        composeRule.setContent {
            NavigationRow(
                "Mapa",
                onClick = { opened++ },
                summary = "Lugares de tu municipio",
                icon = R.drawable.icon_map,
            )
        }

        composeRule.onNodeWithText("Lugares de tu municipio").assertIsDisplayed()
        composeRule.onNodeWithText("Mapa").performClick()

        assertEquals(1, opened)
    }

    // Touched by the whole block, and never smaller than the accessibility minimum, even without summary or icon.
    @Test
    fun theWholeRowIsTouchedAndIsLargeEnough() {
        composeRule.setContent { NavigationRow("Durante el apagón", onClick = {}) }

        composeRule
            .onNodeWithText("Durante el apagón")
            .assertHasClickAction()
            .assertHeightIsAtLeast(TouchTargets.minimum)
    }
}
