package io.github.lifeofaitor.kitapagon.feature.map

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.packageformat.Place
import io.github.lifeofaitor.kitapagon.feature.map.TestPlaces.IRUN
import io.github.lifeofaitor.kitapagon.feature.map.TestPlaces.PHARMACY
import io.github.lifeofaitor.kitapagon.feature.map.TestPlaces.readyState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MapScreenContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val requestedActions = mutableListOf<String>()

    @Test
    fun explainsWhenNoMapIsInstalledAndOffersToChooseTheMunicipality() {
        showContent(MapScreenState.NoPackageInstalled)

        composeRule.onNodeWithText("Todavía no hay ningún mapa instalado", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Elegir municipio").performClick()
        assertEquals(listOf("choose municipality"), requestedActions)
    }

    @Test
    fun namesTheDamagedPackageAndOffersTheListToDeleteIt() {
        showContent(MapScreenState.PackageDamaged(IRUN))

        composeRule.onNodeWithText("El mapa ES-20045 está dañado", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Mis municipios").performClick()
        assertEquals(listOf("open municipalities"), requestedActions)
    }

    @Test
    fun namesTheMunicipalityOnTheScreenAndOpensTheListOfMunicipalities() {
        showContent(readyState().copy(name = "Irun", dataVersion = "2026-12-02"))

        composeRule.onNodeWithText("Irun").assertIsDisplayed()
        composeRule.onNodeWithText("Datos del 2 de diciembre de 2026").assertIsDisplayed()
        composeRule.onNodeWithText("Mis municipios").performClick()
        assertEquals(listOf("open municipalities"), requestedActions)
    }

    @Test
    fun showsALoadingMessageWhileReadingThePackage() {
        showContent(MapScreenState.Loading)

        composeRule.onNodeWithText("Cargando el mapa", substring = true).assertIsDisplayed()
    }

    @Test
    fun showsTheMapWithTheOpenStreetMapAttributionAlwaysVisible() {
        showContent(readyState())

        composeRule.onNodeWithText(FAKE_MAP_TEXT).assertIsDisplayed()
        composeRule.onNodeWithText("© OpenStreetMap (ODbL)", substring = true).assertIsDisplayed()
    }

    @Test
    fun marksTheMapAsTheSelectedViewAndOffersTheList() {
        showContent(readyState())

        composeRule.onNodeWithText("Mapa").assertIsSelected()
        composeRule.onNodeWithText("Lista").performClick()

        assertEquals(listOf("show list"), requestedActions)
    }

    @Test
    fun showsTheListInsteadOfTheMapWhenTheListIsSelected() {
        showContent(readyState(), PlacesInteraction(viewMode = MapViewMode.LIST))

        composeRule.onNodeWithText("Aroia Larrea").assertIsDisplayed()
        composeRule.onNodeWithText(FAKE_MAP_TEXT).assertDoesNotExist()
    }

    @Test
    fun showsTheDetailsOfTheSelectedPlaceOnTheMap() {
        showContent(readyState(), PlacesInteraction(selectedPlace = PHARMACY))

        composeRule.onNodeWithText("Aroia Larrea").assertIsDisplayed()
    }

    @Test
    fun warnsWhenThePlacesAreDamagedButKeepsTheMap() {
        showContent(readyState(places = emptyList()).copy(arePlacesDamaged = true))

        composeRule.onNodeWithText("Los lugares de este mapa están dañados", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(FAKE_MAP_TEXT).assertIsDisplayed()
    }

    @Test
    fun explainsWhyThePhoneCannotDrawTheMapAndOffersTheList() {
        showContent(readyState(), canDrawMap = false)

        composeRule.onNodeWithText("Este móvil no puede dibujar el mapa", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(FAKE_MAP_TEXT).assertDoesNotExist()
        composeRule.onNodeWithText("Ver la lista").performClick()
        assertEquals(listOf("show list"), requestedActions)
    }

    @Test
    fun showsTheDetailsOfAPlaceChosenInTheListEvenWhenThePhoneCannotDrawTheMap() {
        showContent(readyState(), PlacesInteraction(selectedPlace = PHARMACY), canDrawMap = false)

        composeRule.onNodeWithText("Aroia Larrea").assertIsDisplayed()
        composeRule.onNodeWithText("Este móvil no puede dibujar el mapa", substring = true).assertIsDisplayed()
    }

    @Test
    fun keepsTheListWhenThePhoneCannotDrawTheMap() {
        showContent(readyState(), PlacesInteraction(viewMode = MapViewMode.LIST), canDrawMap = false)

        composeRule.onNodeWithText("Aroia Larrea").assertIsDisplayed()
        composeRule.onNodeWithText("Este móvil no puede dibujar el mapa", substring = true).assertDoesNotExist()
    }

    private fun showContent(
        state: MapScreenState,
        interaction: PlacesInteraction = PlacesInteraction(),
        canDrawMap: Boolean = true,
    ) {
        val actions = recordingActions()
        composeRule.setContent {
            MapScreenContent(state = state, interaction = interaction, actions = actions) { _, _: Place? ->
                MapIfThePhoneCanDrawIt(canDrawMap, actions.onShowList) { Text(FAKE_MAP_TEXT) }
            }
        }
    }

    private fun recordingActions() =
        MapScreenActions(
            onShowMap = { requestedActions += "show map" },
            onShowList = { requestedActions += "show list" },
            onCloseDetails = { requestedActions += "close details" },
            onPlaceChosenInList = { requestedActions += "place chosen" },
            onListCategorySelected = { requestedActions += "category selected" },
            onCallPhone = { true },
            onChooseMunicipality = { requestedActions += "choose municipality" },
            onOpenMunicipalities = { requestedActions += "open municipalities" },
        )

    private companion object {
        const val FAKE_MAP_TEXT = "fake map"
    }
}
