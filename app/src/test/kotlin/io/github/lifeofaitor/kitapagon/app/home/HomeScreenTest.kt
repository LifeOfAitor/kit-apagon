package io.github.lifeofaitor.kitapagon.app.home

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.app.navigation.HomeNavigation
import io.github.lifeofaitor.kitapagon.app.navigation.ReadingNavigation
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    // The screens the home screen asked to open, in order.
    private val opened = mutableListOf<String>()
    private val navigation =
        HomeNavigation(
            reading =
                ReadingNavigation(
                    onOpenGuide = { opened += "guide" },
                    onOpenBatteryTips = { opened += "battery tips" },
                    onOpenWikipedia = { opened += "wikipedia" },
                ),
            onOpenMap = { opened += "map" },
            onOpenMesh = { opened += "mesh" },
            onOpenUpdates = { opened += "updates" },
            onOpenAbout = { opened += "about" },
        )

    @Test
    fun showsTheAppNameAsAHeading() {
        showHomeScreen(isDialerUnavailable = false)

        composeRule
            .onNodeWithText("Kit Apagón")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    @Test
    fun alwaysShowsTheEmergencyNumberNotice() {
        showHomeScreen(isDialerUnavailable = false)

        composeRule.onNodeWithText("Llamar al 112").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "eu")
    fun withThePhoneInBasqueItIsInBasque() {
        showHomeScreen(isDialerUnavailable = false)

        composeRule.onNodeWithText("Kit Apagón").assertIsDisplayed()
        composeRule.onNodeWithText("Deitu 112ra").assertIsDisplayed()
        composeRule.onNodeWithText("Zer egin itzalaldi batean").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun explainsWhatToDoWhenTheDeviceCannotDial() {
        showHomeScreen(isDialerUnavailable = true)

        composeRule.onNodeWithText(DIALER_UNAVAILABLE_MESSAGE, substring = true).assertIsDisplayed()
    }

    @Test
    fun hidesTheDialerMessageWhenTheDeviceCanDial() {
        showHomeScreen(isDialerUnavailable = false)

        composeRule.onNodeWithText(DIALER_UNAVAILABLE_MESSAGE, substring = true).assertDoesNotExist()
    }

    @Test
    fun theMapButtonOpensTheMap() {
        showHomeScreen(isDialerUnavailable = false)

        composeRule
            .onNodeWithText("Mapa")
            .performScrollTo()
            .assertHasClickAction()
            .performClick()

        assertEquals(listOf("map"), opened)
    }

    @Test
    fun theBatteryTipsOpenFromTheHomeScreenAndSayTheyAreNotOfficial() {
        showHomeScreen(isDialerUnavailable = false)

        composeRule.onNodeWithText("Consejos para que el móvil aguante más. No es una fuente oficial.").assertExists()
        composeRule
            .onNodeWithText("Ahorrar batería")
            .performScrollTo()
            .assertHasClickAction()
            .performClick()

        assertEquals(listOf("battery tips"), opened)
    }

    @Test
    fun theLegalNoticesAndThePrivacyPolicyAreOneTouchAway() {
        showHomeScreen(isDialerUnavailable = false)

        composeRule.onNodeWithText("Acerca de").assertHasClickAction().performClick()

        assertEquals(listOf("about"), opened)
    }

    @Test
    fun theGuideButtonOpensTheGuide() {
        showHomeScreen(isDialerUnavailable = false)

        composeRule.onNodeWithText("Qué hacer en un apagón").assertHasClickAction().performClick()

        assertEquals(listOf("guide"), opened)
    }

    @Test
    fun theMeshButtonOpensMessagesNearby() {
        showHomeScreen(isDialerUnavailable = false)

        composeRule
            .onNodeWithText("Mensajes cerca")
            .performScrollTo()
            .assertHasClickAction()
            .performClick()

        assertEquals(listOf("mesh"), opened)
    }

    @Test
    fun theWikipediaButtonOpensTheEssentialWikipedia() {
        showHomeScreen(isDialerUnavailable = false)

        composeRule
            .onNodeWithText("Wikipedia esencial")
            .performScrollTo()
            .assertHasClickAction()
            .performClick()

        assertEquals(listOf("wikipedia"), opened)
    }

    @Test
    fun theUpdatesComeAfterEverythingThatWorksWithoutAConnection() {
        showHomeScreen(isDialerUnavailable = false)

        composeRule
            .onNodeWithText("Actualizar mapas y Wikipedia")
            .performScrollTo()
            .assertHasClickAction()
            .performClick()

        assertEquals(listOf("updates"), opened)
    }

    private fun showHomeScreen(isDialerUnavailable: Boolean) {
        composeRule.setContent {
            HomeScreen(
                isDialerUnavailable = isDialerUnavailable,
                onCallEmergencyNumber = {},
                navigation = navigation,
            )
        }
    }

    private companion object {
        const val DIALER_UNAVAILABLE_MESSAGE = "no puede abrir el teléfono"
    }
}
