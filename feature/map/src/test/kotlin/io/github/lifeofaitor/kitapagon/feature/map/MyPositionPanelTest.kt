package io.github.lifeofaitor.kitapagon.feature.map

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.packageformat.GeographicPoint
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MyPositionPanelTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val taps = mutableListOf<String>()
    private val position = MyPosition(GeographicPoint(latitude = 40.4168, longitude = -3.7038), 12.4f, 0)

    @Test
    fun whileOffThereIsOnlyTheButton() {
        show(WhereIAm.Off)

        composeRule.onNodeWithText("Dónde estoy").performClick()
        composeRule.onNodeWithText("Apagar").assertDoesNotExist()
        assertEquals(listOf("where am I"), taps)
    }

    @Test
    fun saysItIsSearchingAndCanBeTurnedOff() {
        show(WhereIAm.Searching(satellitesHeard = 0, isTakingLong = false))

        composeRule.onNodeWithText("todavía no detecta ningún satélite", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Apagar").performClick()
        assertEquals(listOf("turn off"), taps)
    }

    @Test
    fun saysHowManySatellitesTheGpsHears() {
        show(WhereIAm.Searching(satellitesHeard = 5, isTakingLong = true))

        composeRule.onNodeWithText("El GPS detecta 5 satélites", substring = true).assertIsDisplayed()
    }

    // Under a roof it is normal; out in the open, the GPS of the phone may not work (seen on the A51 with crDroid).
    @Test
    fun saysWhenTheGpsHearsNoSatelliteForALongTime() {
        show(WhereIAm.Searching(satellitesHeard = 0, isTakingLong = true))

        composeRule.onNodeWithText("no detecta ningún satélite", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("puede que el GPS de este móvil no funcione", substring = true).assertIsDisplayed()
    }

    @Test
    fun saysHowFarOffThePositionMayBe() {
        show(WhereIAm.Found(position, isOnTheMap = true))

        composeRule.onNodeWithText("Estás en el punto azul, con un margen de unos 12 m.").assertIsDisplayed()
    }

    @Test
    fun saysWhenThePhoneIsOutsideTheMap() {
        show(WhereIAm.Found(position, isOnTheMap = false))

        composeRule.onNodeWithText("Estás fuera del mapa de Villa de Ejemplo.").assertIsDisplayed()
    }

    @Test
    fun leadsToTheLocationSettingsWhenTheLocationIsOff() {
        show(WhereIAm.LocationSwitchedOff)

        composeRule.onNodeWithText("La ubicación del móvil está apagada", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Ajustes de ubicación").performClick()
        assertEquals(listOf("location settings"), taps)
    }

    @Test
    fun leadsToTheAppSettingsWithoutThePermission() {
        show(WhereIAm.PermissionMissing)

        composeRule.onNodeWithText("necesita el permiso de ubicación", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Ajustes de la app").performClick()
        assertEquals(listOf("app settings"), taps)
    }

    @Test
    fun explainsWhyTheApproximateLocationIsNotEnough() {
        show(WhereIAm.OnlyApproximate)

        composeRule.onNodeWithText("el error es de kilómetros", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Ajustes de la app").assertIsDisplayed()
    }

    private fun show(whereIAm: WhereIAm) {
        composeRule.setContent {
            MyPositionPanel(
                whereIAm = whereIAm,
                municipalityName = "Villa de Ejemplo",
                actions =
                    MyPositionActions(
                        onWhereIAm = { taps += "where am I" },
                        onTurnOff = { taps += "turn off" },
                        onOpenLocationSettings = { taps += "location settings" },
                        onOpenAppSettings = { taps += "app settings" },
                    ),
            )
        }
    }
}
