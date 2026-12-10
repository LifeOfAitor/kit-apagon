package io.github.lifeofaitor.kitapagon.feature.map

import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeepTheScreenOnTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var isWanted by mutableStateOf(true)
    private var isShown by mutableStateOf(true)
    private lateinit var view: View

    @Test
    fun keepsTheScreenOnOnlyWhileWanted() {
        show()
        composeRule.runOnIdle { assertTrue(view.keepScreenOn) }

        isWanted = false

        composeRule.runOnIdle { assertFalse(view.keepScreenOn) }
    }

    @Test
    fun letsTheScreenGoWhenItLeaves() {
        show()

        isShown = false

        composeRule.runOnIdle { assertFalse(view.keepScreenOn) }
    }

    private fun show() {
        composeRule.setContent {
            view = LocalView.current
            if (isShown) KeepTheScreenOn(isWanted)
        }
    }
}
