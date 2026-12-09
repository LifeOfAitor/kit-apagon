package io.github.lifeofaitor.kitapagon.feature.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.packageformat.Place
import io.github.lifeofaitor.kitapagon.feature.map.TestPlaces.IRUN
import io.github.lifeofaitor.kitapagon.feature.map.TestPlaces.PHARMACY
import io.github.lifeofaitor.kitapagon.feature.map.TestPlaces.readyState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    @Test
    fun keepsTheSelectedPlaceInTheVisiblePartOfTheMap() {
        showSelectedPharmacy()

        val mapBottom = composeRule.onNodeWithTag(MAP_TAG).getBoundsInRoot().bottom
        val detailsTop = composeRule.onNodeWithText("Aroia Larrea").getBoundsInRoot().top
        assertTrue("the details cover the map: $mapBottom > $detailsTop", mapBottom <= detailsTop)
    }

    // A phone held sideways with the largest text leaves very little height for the details.
    @Test
    fun reachesTheCallAndTheSourceOfAPlaceWhenTheHeightIsShort() {
        showSelectedPharmacy(heightOfTheScreen = SHORT_SCREEN_HEIGHT_DP)

        composeRule.onNodeWithText("Llamar al +34 943 000 000").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Fuente: OpenStreetMap", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun leavesAtLeastAThirdOfTheHeightToTheMapWhenThePlaceIsOpen() {
        showSelectedPharmacy(heightOfTheScreen = SHORT_SCREEN_HEIGHT_DP)

        val map = composeRule.onNodeWithTag(MAP_TAG).getBoundsInRoot()
        val screenBottom = composeRule.onRoot().getBoundsInRoot().bottom
        val mapHeight = map.bottom - map.top
        val mapAndDetailsHeight = screenBottom - map.top
        assertTrue("the map keeps $mapHeight of $mapAndDetailsHeight", mapHeight * 3 >= mapAndDetailsHeight)
    }

    private fun showSelectedPharmacy(heightOfTheScreen: Int? = null) {
        val actions = recordingActions()
        val screenModifier = heightOfTheScreen?.let { Modifier.height(it.dp) } ?: Modifier.fillMaxSize()
        composeRule.setContent {
            Box(modifier = screenModifier) {
                MapScreenContent(
                    state = readyState(),
                    interaction = PlacesInteraction(selectedPlace = PHARMACY),
                    actions = actions,
                ) { _, _: Place? -> Box(modifier = Modifier.fillMaxSize().testTag(MAP_TAG)) }
            }
        }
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
        const val MAP_TAG = "map"
        const val SHORT_SCREEN_HEIGHT_DP = 300
    }
}
