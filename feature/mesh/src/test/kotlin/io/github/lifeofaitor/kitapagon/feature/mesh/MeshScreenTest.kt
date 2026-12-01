package io.github.lifeofaitor.kitapagon.feature.mesh

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MeshScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<String>()

    private fun show(state: MeshScreenState) {
        composeRule.setContent {
            MeshScreen(
                state = state,
                actions =
                    MeshScreenActions(
                        onNicknameChange = { events += "nickname:$it" },
                        onTurnOn = { events += "on" },
                        onTurnOff = { events += "off" },
                        onCallEmergencyNumber = { events += "112" },
                    ),
                isDialerUnavailable = false,
            )
        }
    }

    private fun off(
        sdkInt: Int = 34,
        nickname: String = "Vecino 4821",
    ) = MeshScreenState(MeshStatus.Off, nickname, isBluetoothAvailable = true, wasPermissionDenied = false, sdkInt)

    @Test
    fun beforeTurningOnItSaysTheMessagesArePublicAnyoneCanPickANicknameAndItUsesBattery() {
        show(off())

        composeRule.onNodeWithText("Llamar al 112").assertIsDisplayed()
        composeRule.onNodeWithText("Los mensajes son públicos", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Cualquiera puede ponerse cualquier apodo", substring = true).performScrollTo()
        composeRule.onNodeWithText("gasta batería", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("identidad nueva", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("permiso de ubicación", substring = true).assertDoesNotExist()
    }

    @Test
    fun upToAndroid11ItExplainsWhyAndroidAsksForTheLocation() {
        show(off(sdkInt = 26))

        composeRule
            .onNodeWithText(
                "Kit Apagón no usa tu ubicación",
                substring = true,
            ).performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("mientras la app está abierta", substring = true).assertDoesNotExist()
    }

    @Test
    fun onAndroid10And11ItSaysItOnlySearchesWithTheAppOpen() {
        show(off(sdkInt = 30))

        composeRule
            .onNodeWithText(
                "mientras la app está abierta",
                substring = true,
            ).performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun turnsOnWithTheNicknameWrittenAndRefusesAnEmptyOne() {
        show(off(nickname = ""))

        composeRule.onNodeWithText("Encender").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("Escribe un apodo", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Tu apodo").performTextReplacement("Ana")
        assertEquals(listOf("nickname:Ana"), events)
    }

    @Test
    fun theTurnOnButtonAsksToTurnOn() {
        show(off())

        composeRule.onNodeWithText("Encender").performScrollTo().performClick()

        assertEquals(listOf("on"), events)
    }

    @Test
    fun saysWhenAPermissionWasRefused() {
        show(off().copy(wasPermissionDenied = true))

        composeRule.onNodeWithText("Sin ese permiso", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun whenOnItShowsTheNicknameAndTurnsOff() {
        val session = MeshSession().apply { turnOn("Ana") }
        show(off().copy(status = session.status.value))

        composeRule.onNodeWithText("Te presentas como «Ana»", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Apagar").performScrollTo().performClick()

        assertEquals(listOf("off"), events)
    }

    @Test
    fun aPhoneWithoutBluetoothLowEnergyIsToldItCannotUseIt() {
        show(off().copy(isBluetoothAvailable = false))

        composeRule.onNodeWithText("no tiene Bluetooth de bajo consumo", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Encender").assertDoesNotExist()
    }
}
