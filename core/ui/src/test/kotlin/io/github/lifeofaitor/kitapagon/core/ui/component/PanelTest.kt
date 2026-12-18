package io.github.lifeofaitor.kitapagon.core.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Upright the content takes the whole width; sideways or on a tablet it stays in the middle, 600 dp wide at most. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w1000dp-h600dp")
class PanelTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun aNarrowColumnTakesTheWholeWidth() = assertLine(NARROW, left = 16.dp, width = 328.dp) { LineInAColumn() }

    @Test
    fun aWideColumnStaysInTheMiddle() = assertLine(WIDE, left = 216.dp, width = 568.dp) { LineInAColumn() }

    @Test
    fun aNarrowListTakesTheWholeWidth() = assertLine(NARROW, left = 16.dp, width = 328.dp) { LineInAList() }

    @Test
    fun aWideListStaysInTheMiddle() = assertLine(WIDE, left = 216.dp, width = 568.dp) { LineInAList() }

    private fun assertLine(
        screenWidth: Dp,
        left: Dp,
        width: Dp,
        screen: @Composable () -> Unit,
    ) {
        composeRule.setContent { Box(Modifier.requiredSize(screenWidth, HEIGHT)) { screen() } }

        composeRule.onNodeWithText(LINE).assertWidthIsEqualTo(width).assertLeftPositionInRootIsEqualTo(left)
    }

    @Composable
    private fun LineInAColumn() = PanelColumn { Text(LINE, Modifier.fillMaxWidth()) }

    @Composable
    private fun LineInAList() = PanelList { item { Text(LINE, Modifier.fillMaxWidth()) } }

    private companion object {
        const val LINE = "Una línea"
        val NARROW = 360.dp
        val WIDE = 1000.dp
        val HEIGHT = 500.dp
    }
}
