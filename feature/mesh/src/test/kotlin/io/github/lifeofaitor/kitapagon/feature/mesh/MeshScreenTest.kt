package io.github.lifeofaitor.kitapagon.feature.mesh

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.mesh.PeerId
import io.github.lifeofaitor.kitapagon.core.mesh.PublicMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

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
                        bluetooth = BluetoothActions({ events += "bluetooth" }) { events += "settings" },
                        settings = SettingsActions({ events += "location settings" }) { events += "app settings" },
                        chat = MeshChatActions({ events += "draft:$it" }) { events += "send" },
                    ),
            )
        }
    }

    private fun off(
        sdkInt: Int = 34,
        nickname: String = "Vecino 4821",
        bluetooth: BluetoothState = BluetoothState(isAvailable = true, isOn = true),
    ) = MeshScreenState(MeshStatus.Off(), nickname, bluetooth, TurnOnProgress.IDLE, sdkInt = sdkInt)

    private val ana = MeshSession().apply { turnOn("Ana") }.status.value as MeshStatus.On

    private fun on(
        bluetooth: BluetoothState = BluetoothState(isAvailable = true, isOn = true),
        chat: MeshChatState = MeshChatState(),
    ) = off(bluetooth = bluetooth).copy(status = ana, chat = chat)

    @Test
    fun beforeTurningOnItSaysTheMessagesArePublicAnyoneCanPickANicknameAndItUsesBattery() {
        show(off())

        composeRule.onNodeWithText("Esta app no sustituye al 112", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Llamar al 112").assertDoesNotExist()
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

    // After two refusals Android no longer asks, so the permission can only be given in the settings of the app.
    @Test
    fun whenAPermissionWasRefusedItOpensTheSettingsOfTheApp() {
        show(off().copy(turnOnProgress = TurnOnProgress.PERMISSION_DENIED))

        composeRule.onNodeWithText("Sin ese permiso", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Ajustes de la app").performScrollTo().performClick()

        assertEquals(listOf("app settings"), events)
    }

    @Test
    fun withoutARefusalThereIsNoButtonToTheSettingsOfTheApp() {
        show(off())

        composeRule.onNodeWithText("Ajustes de la app").assertDoesNotExist()
    }

    @Test
    fun whenOnItShowsTheNicknameAndTurnsOff() {
        show(on())

        composeRule.onNodeWithText("Te presentas como «Ana»", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Activar el Bluetooth").assertDoesNotExist()
        composeRule.onNodeWithText("Apagar").assertIsDisplayed().performClick()

        assertEquals(listOf("off"), events)
    }

    @Test
    fun withBluetoothOffItSaysThePhoneWillAskToTurnItOn() {
        show(off(bluetooth = BluetoothState(isAvailable = true, isOn = false)))

        composeRule.onNodeWithText("te pedirá activarlo", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Encender").performScrollTo().performClick()

        assertEquals(listOf("on"), events)
    }

    @Test
    fun saysBluetoothIsNeededWhenTheRequestWasRefused() {
        show(
            off(
                bluetooth = BluetoothState(isAvailable = true, isOn = false),
            ).copy(turnOnProgress = TurnOnProgress.BLUETOOTH_REFUSED),
        )

        composeRule.onNodeWithText("necesita el Bluetooth activado", substring = true).performScrollTo()
        composeRule.onNodeWithText("te pedirá activarlo", substring = true).assertDoesNotExist()
    }

    @Test
    fun withBluetoothAlreadyOnItSaysNothingAboutIt() {
        show(off())

        composeRule.onNodeWithText("Bluetooth está desactivado", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Ajustes de Bluetooth").assertDoesNotExist()
    }

    @Test
    fun afterTurningOffItSuggestsTurningOffTheBluetoothTheMeshTurnedOn() {
        show(off(bluetooth = BluetoothState(isAvailable = true, isOn = true, wasTurnedOnForTheMesh = true)))

        composeRule.onNodeWithText("puedes desactivarlo para ahorrar", substring = true).performScrollTo()
        composeRule.onNodeWithText("Ajustes de Bluetooth").performScrollTo().performClick()

        assertEquals(listOf("settings"), events)
    }

    // On a small phone of 640dp: in the default test window, shorter than any phone, the header would scroll.
    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun whileOnItWarnsThatBluetoothWasSwitchedOffAndAsksToTurnItOn() {
        show(on(BluetoothState(isAvailable = true, isOn = false)))

        composeRule.onNodeWithText("no funciona hasta que lo actives", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Todavía no hay ningún móvil cerca", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Activar el Bluetooth").assertIsDisplayed().performClick()

        assertEquals(listOf("bluetooth"), events)
    }

    @Test
    fun withTheLocationOffItSaysThisPhoneWillNotFindAnyoneAndOpensTheLocationSettings() {
        show(off(sdkInt = 30).copy(radioLimits = RadioLimits(isLocationOff = true)))

        composeRule.onNodeWithText("La ubicación del móvil está desactivada", substring = true).performScrollTo()
        composeRule.onNodeWithText("solo pueden encontrarlo los demás", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Ajustes de ubicación").performScrollTo().performClick()

        assertEquals(listOf("location settings"), events)
    }

    @Test
    fun withTheLocationOnItSaysNothingAboutIt() {
        show(off(sdkInt = 30))

        composeRule.onNodeWithText("permiso de ubicación", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Ajustes de ubicación").assertDoesNotExist()
    }

    // On a small phone of 640dp: in the default test window, shorter than any phone, the header would scroll.
    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun whileOnWithTheLocationOffTheHeaderSaysOnlyOthersCanFindThisPhone() {
        show(on().copy(radioLimits = RadioLimits(isLocationOff = true)))

        composeRule.onNodeWithText("solo pueden encontrarlo ellos", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Ajustes de ubicación").assertIsDisplayed().performClick()

        assertEquals(listOf("location settings"), events)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun whileOnAPhoneThatCannotAdvertiseIsToldThatTheOthersCannotFindIt() {
        show(on().copy(radioLimits = RadioLimits(isAdvertisingFailing = true)))

        composeRule.onNodeWithText("ellos no te encuentran a ti", substring = true).assertIsDisplayed()
    }

    @Test
    fun whileOnAPhoneThatAdvertisesSaysNothingAboutIt() {
        show(on())

        composeRule.onNodeWithText("no consigue anunciarse", substring = true).assertDoesNotExist()
    }

    @Test
    fun withBluetoothOffItOnlyAsksForBluetooth() {
        val bluetoothOff = BluetoothState(isAvailable = true, isOn = false)

        show(on(bluetoothOff).copy(radioLimits = RadioLimits(isAdvertisingFailing = true)))

        composeRule.onNodeWithText("no consigue anunciarse", substring = true).assertDoesNotExist()
    }

    @Test
    fun afterTheAppClosedWithTheMeshOnItSaysWhyItIsOffAndThatTheMessagesAreGone() {
        show(off().copy(status = MeshStatus.Off(OffReason.CLOSED_WITH_THE_APP)))

        composeRule.onNodeWithText("se apagó porque la app se cerró", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Los mensajes de entonces se han perdido", substring = true).assertIsDisplayed()
    }

    @Test
    fun afterTurningOffForLowBatteryItSaysWhyAndHowToUseItAgain() {
        show(off().copy(status = MeshStatus.Off(OffReason.LOW_BATTERY)))

        composeRule.onNodeWithText("le queda un 15 % o menos", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("sin cargar el móvil, se volverá a apagar", substring = true).assertIsDisplayed()
    }

    @Test
    fun turnedOffAsUsualItSaysNothingAboutWhy() {
        show(off())

        composeRule.onNodeWithText("se apagó porque la app se cerró", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("se apagó solo", substring = true).assertDoesNotExist()
    }

    @Test
    fun aPhoneWithoutBluetoothLowEnergyIsToldItCannotUseIt() {
        show(off(bluetooth = BluetoothState(isAvailable = false, isOn = false)))

        composeRule.onNodeWithText("no tiene Bluetooth de bajo consumo", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Encender").assertDoesNotExist()
    }

    @Test
    fun whileOnItSaysWhoIsNearAndThatItKeepsSearching() {
        show(on())

        composeRule.onNodeWithText("Todavía no hay ningún móvil cerca", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Todavía no hay mensajes.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun itListsTheNearbyPhones() {
        show(on(chat = MeshChatState(nearbyPhones = listOf("Luis", "Marta"))))

        composeRule.onNodeWithText("2 móviles cerca: Luis, Marta").assertIsDisplayed()
    }

    @Test
    fun itShowsTheMessagesAndMarksThoseOfThisPhone() {
        val messages =
            listOf(
                PublicMessage(PeerId.of(ByteArray(8) { 0x44 }), "Luis", "Hay agua en la plaza", 0),
                PublicMessage(ana.identity.peerId, "Ana", "Gracias", 0),
            )

        show(on(chat = MeshChatState(messages = messages)))

        val theirs = composeRule.onNodeWithText("Hay agua en la plaza").performScrollTo().getBoundsInRoot()
        val mine = composeRule.onNodeWithText("Gracias").performScrollTo().getBoundsInRoot()
        composeRule.onNodeWithText("Luis").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Tú").performScrollTo().assertIsDisplayed()
        assertTrue("This phone's messages go on the right", mine.right > theirs.right && mine.left > theirs.left)
    }

    // The 112 reminder and the off button stay at the top, and the message being written at the bottom, so a long
    // chat never pushes them out of sight.
    @Test
    fun withALongChatTheReminderTheOffButtonTheNewestMessageAndSendAreInSight() {
        val luis = PeerId.of(ByteArray(8) { 0x44 })
        val messages = (1..40).map { PublicMessage(luis, "Luis", "Mensaje número $it", 0) }

        show(on(chat = MeshChatState(messages = messages, draft = "Hola")))

        composeRule.onNodeWithText("Esta app no sustituye al 112", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Apagar").assertIsDisplayed()
        composeRule.onNodeWithText("Mensaje número 40").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Enviar").assertIsDisplayed()
    }

    // A phone sideways with the largest text of Android 10, as on the Moto G7 Plus: the header could fill the screen
    // and leave no room for a single message.
    @Test
    @Config(qualifiers = "w640dp-h360dp")
    fun sidewaysWithLargeTextTheNewestMessageIsEntirelyVisible() {
        RuntimeEnvironment.setFontScale(LARGEST_FONT_SCALE_OF_ANDROID_10)
        val luis = PeerId.of(ByteArray(8) { 0x44 })
        val messages = (1..40).map { PublicMessage(luis, "Luis", "Mensaje número $it", 0) }

        val bluetoothOff = BluetoothState(isAvailable = true, isOn = false)

        show(on(bluetooth = bluetoothOff, chat = MeshChatState(messages = messages)))

        composeRule.onNodeWithText("Mensaje número 40").assertIsEntirelyVisible()
        composeRule.onNodeWithText("Apagar").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Enviar").assertIsEntirelyVisible()
    }

    // As in any chat, a tap outside the message being written closes the keyboard; the buttons keep working. On a
    // small phone of 640dp: the default test window is shorter than any phone, and the fixed parts would fill it.
    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun aTapOutsideTheMessageBeingWrittenTakesTheFocusAwayFromIt() {
        val luis = PeerId.of(ByteArray(8) { 0x44 })
        val messages = listOf(PublicMessage(luis, "Luis", "Hay agua en la plaza", 0))
        show(on(chat = MeshChatState(messages = messages, draft = "Hola")))
        val field = composeRule.onNode(hasSetTextAction())

        field.performClick().assertIsFocused()
        composeRule.onNodeWithText("Hay agua en la plaza").performScrollTo().performClick()

        field.assertIsNotFocused()
        composeRule.onNodeWithContentDescription("Enviar").performClick()
        assertEquals(listOf("send"), events)
    }

    @Test
    fun aWrittenMessageIsSentAndTheScreenSaysItIsPublic() {
        show(on(chat = MeshChatState(draft = "Hola")))

        composeRule.onNodeWithText("cualquiera que esté cerca", substring = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Enviar").assertIsDisplayed().performClick()

        assertEquals(listOf("send"), events)
    }

    @Test
    fun anEmptyOrTooLongMessageCannotBeSent() {
        show(on(chat = MeshChatState(draft = "a".repeat(100))))

        composeRule.onNodeWithText("demasiado largo", substring = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Enviar").assertIsNotEnabled()
    }

    @Test
    fun withoutBluetoothNothingCanBeSent() {
        show(on(bluetooth = BluetoothState(isAvailable = true, isOn = false), chat = MeshChatState(draft = "Hola")))

        composeRule.onNodeWithContentDescription("Enviar").assertIsNotEnabled()
    }

    // A scrolling area or the edge of the screen clips what it hides, so the visible bounds are smaller.
    private fun SemanticsNodeInteraction.assertIsEntirelyVisible() {
        assertEquals(getUnclippedBoundsInRoot(), getBoundsInRoot())
    }

    private companion object {
        const val LARGEST_FONT_SCALE_OF_ANDROID_10 = 1.3f
    }
}
