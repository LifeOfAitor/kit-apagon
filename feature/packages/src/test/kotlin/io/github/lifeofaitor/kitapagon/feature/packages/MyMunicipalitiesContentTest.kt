package io.github.lifeofaitor.kitapagon.feature.packages

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadProgress
import io.github.lifeofaitor.kitapagon.core.packageformat.PackageId
import io.github.lifeofaitor.kitapagon.core.packageformat.essentialWikipedia
import io.github.lifeofaitor.kitapagon.core.packageformat.municipalityList
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MyMunicipalitiesContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val requested = mutableListOf<String>()
    private val irun =
        InstalledMunicipality(
            PackageId.parseOrNull("ES-20045")!!,
            "Irun",
            "Gipuzkoa",
            "2026-12-02",
            3_555_811,
            isShown = true,
        )
    private val bilbao =
        InstalledMunicipality(
            PackageId.parseOrNull("ES-48020")!!,
            "Bilbao",
            "Bizkaia",
            null,
            7_000_000,
            isShown = false,
        )

    @Test
    fun withoutMunicipalitiesOffersToAddOne() {
        show(MyMunicipalitiesState(municipalities = emptyList()))

        composeRule.onNodeWithText("Todavía no hay ningún municipio descargado.").assertIsDisplayed()
        composeRule.onNodeWithText("Añadir municipio").performClick()
        assertEquals(listOf("add"), requested)
    }

    @Test
    fun showsEachMunicipalityWithItsProvinceAndSizeAndWhichOneIsOnTheMap() {
        show(MyMunicipalitiesState(municipalities = listOf(irun, bilbao)))

        composeRule.onNodeWithText("Gipuzkoa · 3,6 MB").assertIsDisplayed()
        composeRule.onNodeWithText("Datos del 2 de diciembre de 2026").assertIsDisplayed()
        composeRule.onNodeWithText("Se muestra en el mapa").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Ver en el mapa"))
        composeRule.onNodeWithText("Ver en el mapa").performClick()
        assertEquals(listOf("show ES-48020"), requested)
    }

    @Test
    fun warnsMoreClearlyWhenTheMunicipalityIsTheOnlyMap() {
        show(MyMunicipalitiesState(municipalities = listOf(irun), pendingDeletion = irun))

        composeRule.onNodeWithText("Es tu único mapa", substring = true).assertIsDisplayed()
    }

    @Test
    fun asksBeforeDeletingAndSaysHowMuchSpaceItFrees() {
        show(MyMunicipalitiesState(municipalities = listOf(irun, bilbao), pendingDeletion = irun))

        composeRule.onNodeWithText("¿Borrar Irun?").assertIsDisplayed()
        composeRule.onNodeWithText("Ocupa 3,6 MB", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Cancelar").performClick()
        composeRule.onAllNodesWithText("Borrar").onFirst().performClick()
        assertEquals(listOf("cancel deletion", "ask to delete ES-20045"), requested)
    }

    @Test
    fun confirmsTheDeletionFromTheDialog() {
        show(MyMunicipalitiesState(municipalities = listOf(irun), pendingDeletion = irun))

        composeRule.onAllNodesWithText("Borrar")[1].performClick()

        assertEquals(listOf("confirm deletion"), requested)
    }

    @Test
    fun saysWhenADeletionFailed() {
        show(MyMunicipalitiesState(municipalities = listOf(irun), deletionFailed = true))

        composeRule.onNodeWithText("No se ha podido borrar el municipio", substring = true).assertIsDisplayed()
    }

    @Test
    fun looksForUpdatesAndSaysWhenTheMunicipalitiesAreUpToDate() {
        show(MyMunicipalitiesState(municipalities = listOf(irun)), UpdatesState(check = checkedOn("2026-12-02")))

        composeRule
            .onNodeWithText("Tus municipios tienen los datos más recientes, del 2 de diciembre de 2026.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Buscar actualizaciones").performClick()
        assertEquals(listOf("check"), requested)
    }

    @Test
    fun offersToUpdateTheMunicipalitiesWithOlderData() {
        show(MyMunicipalitiesState(municipalities = listOf(irun)), UpdatesState(check = checkedOn("2027-01-02")))

        composeRule
            .onNodeWithText(
                "Hay datos más recientes, del 2 de enero de 2027",
                substring = true,
            ).assertIsDisplayed()
        composeRule.onNodeWithText("Hay datos más nuevos de este municipio.").assertIsDisplayed()
        composeRule.onNodeWithText("Actualizar").performClick()
        assertEquals(listOf("update ES-20045"), requested)
    }

    @Test
    fun showsHowTheUpdateOfAMunicipalityIsGoing() {
        val running = MunicipalityUpdate.Downloading(DownloadState.Running(DownloadProgress(1_200_000, 3_555_811)))
        show(MyMunicipalitiesState(municipalities = listOf(irun)), UpdatesState(updates = mapOf(irun.id to running)))

        composeRule.onNodeWithText("Descargando: 1,2 MB de 3,6 MB").assertIsDisplayed()
    }

    @Test
    fun explainsWhyItCouldNotLookForUpdates() {
        show(
            MyMunicipalitiesState(municipalities = listOf(irun)),
            UpdatesState(check = UpdateCheck.Failed(ListProblem.NO_CONNECTION)),
        )

        composeRule.onNodeWithText("Comprueba que tienes conexión", substring = true).assertIsDisplayed()
    }

    @Test
    fun offersANewerEssentialWikipediaWithItsDateAndSize() {
        show(MyMunicipalitiesState(municipalities = listOf(irun), essentialWikipediaUpdate = januaryEssential()))

        composeRule
            .onNodeWithText("Hay una Wikipedia esencial más reciente, del 2 de enero de 2027 (4,3 MB).")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Actualizar").performClick()
        assertEquals(listOf("update the essential Wikipedia"), requested)
    }

    @Test
    fun saysWhenTheNewerEssentialWikipediaIsReadyToRead() {
        val installed = januaryEssential(DownloadState.Installed)

        show(MyMunicipalitiesState(municipalities = listOf(irun), essentialWikipediaUpdate = installed))

        composeRule
            .onNodeWithText("Wikipedia esencial actualizada: ya puedes leer la del 2 de enero de 2027.")
            .assertIsDisplayed()
    }

    @Test
    fun aFailedDownloadOfTheEssentialWikipediaSaysWhyAndCanBeTriedAgain() {
        val damaged = januaryEssential(DownloadState.Failed(DownloadProblem.DAMAGED))

        show(MyMunicipalitiesState(municipalities = listOf(irun), essentialWikipediaUpdate = damaged))

        composeRule.onNodeWithText("La Wikipedia esencial ha llegado dañada", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Actualizar").performClick()
        assertEquals(listOf("update the essential Wikipedia"), requested)
    }

    private fun januaryEssential(download: DownloadState? = null) =
        EssentialWikipediaUpdate(essentialWikipedia(generatedOn = "2027-01-02"), download)

    private fun checkedOn(dataVersion: String) = UpdateCheck.Checked(municipalityList().copy(dataVersion = dataVersion))

    private fun show(
        state: MyMunicipalitiesState,
        updates: UpdatesState = UpdatesState(),
    ) {
        composeRule.setContent {
            MyMunicipalitiesContent(
                state,
                MyMunicipalitiesActions(
                    onShow = { requested += "show ${it.id}" },
                    onAskToDelete = { requested += "ask to delete ${it.id}" },
                    onConfirmDeletion = { requested += "confirm deletion" },
                    onCancelDeletion = { requested += "cancel deletion" },
                    onAddMunicipality = { requested += "add" },
                    onCheckForUpdates = { requested += "check" },
                    onUpdate = { requested += "update ${it.id}" },
                    onUpdateEssentialWikipedia = { requested += "update the essential Wikipedia" },
                ),
                updates = updates,
            )
        }
    }
}
