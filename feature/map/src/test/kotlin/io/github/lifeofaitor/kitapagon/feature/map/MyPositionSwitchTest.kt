package io.github.lifeofaitor.kitapagon.feature.map

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MyPositionSwitchTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun turningThePhoneKeepsItOnWithoutMovingTheMapAgain() {
        val restoration = StateRestorationTester(composeRule)
        lateinit var switch: MyPositionSwitch
        restoration.setContent { switch = rememberSaveable(saver = MyPositionSwitch.Saver) { MyPositionSwitch() } }
        composeRule.runOnIdle { switch.turnOnAndCentre() }

        restoration.emulateSavedInstanceStateRestore()

        composeRule.runOnIdle {
            assertTrue(switch.isOn)
            assertFalse(switch.isCentreWanted)
        }
    }

    @Test
    fun turningItOffForgetsTheWishToCentre() {
        val switch = MyPositionSwitch()
        switch.turnOnAndCentre()

        switch.turnOff()

        assertFalse(switch.isOn)
        assertFalse(switch.isCentreWanted)
    }

    @Test
    fun centringOnceKeepsItOn() {
        val switch = MyPositionSwitch()
        switch.turnOnAndCentre()

        switch.centred()

        assertTrue(switch.isOn)
        assertFalse(switch.isCentreWanted)
    }
}
