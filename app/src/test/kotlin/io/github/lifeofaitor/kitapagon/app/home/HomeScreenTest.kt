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
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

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
        var mapRequests = 0
        showHomeScreen(isDialerUnavailable = false, navigation = navigation(onOpenMap = { mapRequests++ }))

        composeRule.onNodeWithText("Ver el mapa").assertHasClickAction().performClick()

        assertEquals(1, mapRequests)
    }

    @Test
    fun theLegalNoticesAndThePrivacyPolicyAreOneTouchAway() {
        var aboutRequests = 0
        showHomeScreen(isDialerUnavailable = false, navigation = navigation(onOpenAbout = { aboutRequests++ }))

        composeRule.onNodeWithText("Acerca de").assertHasClickAction().performClick()

        assertEquals(1, aboutRequests)
    }

    @Test
    fun theGuideButtonOpensTheGuide() {
        var guideRequests = 0
        showHomeScreen(isDialerUnavailable = false, navigation = navigation(onOpenGuide = { guideRequests++ }))

        composeRule.onNodeWithText("Guía: qué hacer en un apagón").assertHasClickAction().performClick()

        assertEquals(1, guideRequests)
    }

    @Test
    fun theMeshButtonOpensMessagesNearby() {
        var meshRequests = 0
        showHomeScreen(isDialerUnavailable = false, navigation = navigation(onOpenMesh = { meshRequests++ }))

        composeRule.onNodeWithText("Mensajes cerca").assertHasClickAction().performClick()

        assertEquals(1, meshRequests)
    }

    @Test
    fun theWikipediaButtonOpensTheEssentialWikipedia() {
        var wikipediaRequests = 0
        showHomeScreen(isDialerUnavailable = false, navigation = navigation(onOpenWikipedia = { wikipediaRequests++ }))

        composeRule
            .onNodeWithText("Wikipedia esencial")
            .performScrollTo()
            .assertHasClickAction()
            .performClick()

        assertEquals(1, wikipediaRequests)
    }

    private fun showHomeScreen(
        isDialerUnavailable: Boolean,
        navigation: HomeNavigation = navigation(),
    ) {
        composeRule.setContent {
            HomeScreen(
                isDialerUnavailable = isDialerUnavailable,
                onCallEmergencyNumber = {},
                navigation = navigation,
            )
        }
    }

    private fun navigation(
        onOpenMap: () -> Unit = {},
        onOpenGuide: () -> Unit = {},
        onOpenMesh: () -> Unit = {},
        onOpenWikipedia: () -> Unit = {},
        onOpenAbout: () -> Unit = {},
    ) = HomeNavigation(onOpenMap, onOpenGuide, onOpenMesh, onOpenWikipedia, onOpenAbout)

    private companion object {
        const val DIALER_UNAVAILABLE_MESSAGE = "no puede abrir el teléfono"
    }
}
