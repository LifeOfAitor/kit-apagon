package io.github.lifeofaitor.kitapagon.feature.packages

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
class UpdatesContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val requested = mutableListOf<String>()
    private val irun =
        InstalledMunicipality(
            checkNotNull(PackageId.parseOrNull("ES-20045")),
            "Irun",
            "Gipuzkoa",
            "2026-12-02",
            3_555_811,
            isShown = true,
        )

    @Test
    fun saysWhatItLooksForAndThatNothingIsDownloadedWithoutAsking() {
        show(UpdatesScreenState(municipalities = listOf(irun)))

        composeRule.onNodeWithText("Actualizaciones").assertIsDisplayed()
        composeRule.onNodeWithText("nada se descarga hasta que lo pides", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Irun").assertIsDisplayed()
        composeRule.onNodeWithText("Datos del 2 de diciembre de 2026").assertIsDisplayed()
    }

    @Test
    fun looksForUpdatesAndSaysWhenEverythingIsUpToDate() {
        show(
            UpdatesScreenState(listOf(irun), EssentialWikipediaStatus.UpToDate("2026-12-03")),
            UpdatesState(check = checkedOn("2026-12-02")),
        )

        composeRule
            .onNodeWithText("Tus municipios tienen los datos más recientes, del 2 de diciembre de 2026.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("La Wikipedia esencial está al día, del 3 de diciembre de 2026.").assertIsDisplayed()
        composeRule.onNodeWithText("Buscar actualizaciones").performClick()
        assertEquals(listOf("check"), requested)
    }

    @Test
    fun cannotLookTwiceAtTheSameTime() {
        show(UpdatesScreenState(municipalities = listOf(irun)), UpdatesState(check = UpdateCheck.Checking))

        composeRule.onNodeWithText("Buscando actualizaciones…").assertIsDisplayed()
        composeRule.onNodeWithText("Buscar actualizaciones").assertIsNotEnabled()
    }

    @Test
    fun withoutMunicipalitiesItStillLooksForTheEssentialWikipedia() {
        show(UpdatesScreenState(emptyList(), EssentialWikipediaStatus.UpToDate(null)), checkedUpdates("2026-12-02"))

        composeRule.onNodeWithText("Todavía no hay ningún municipio descargado", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("La Wikipedia esencial está al día.").assertIsDisplayed()
        composeRule.onNodeWithText("Tus municipios", substring = true).assertDoesNotExist()
    }

    @Test
    fun offersToUpdateTheMunicipalitiesWithOlderData() {
        show(UpdatesScreenState(municipalities = listOf(irun)), checkedUpdates("2027-01-02"))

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

        show(UpdatesScreenState(municipalities = listOf(irun)), UpdatesState(updates = mapOf(irun.id to running)))

        composeRule.onNodeWithText("Descargando: 1,2 MB de 3,6 MB").assertIsDisplayed()
    }

    @Test
    fun explainsWhyItCouldNotLookForUpdates() {
        show(
            UpdatesScreenState(municipalities = listOf(irun)),
            UpdatesState(check = UpdateCheck.Failed(ListProblem.NO_CONNECTION)),
        )

        composeRule.onNodeWithText("Comprueba que tienes conexión", substring = true).assertIsDisplayed()
    }

    @Test
    fun offersANewerEssentialWikipediaWithItsDateAndSize() {
        show(UpdatesScreenState(municipalities = listOf(irun), essentialWikipedia = januaryEssential()))

        composeRule
            .onNodeWithText("Hay una Wikipedia esencial más reciente, del 2 de enero de 2027 (4,3 MB).")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Actualizar").performClick()
        assertEquals(listOf("update the essential Wikipedia"), requested)
    }

    @Test
    fun saysWhenTheNewerEssentialWikipediaIsReadyToRead() {
        show(UpdatesScreenState(listOf(irun), januaryEssential(DownloadState.Installed)))

        composeRule
            .onNodeWithText("Wikipedia esencial actualizada: ya puedes leer la del 2 de enero de 2027.")
            .assertIsDisplayed()
    }

    @Test
    fun aFailedDownloadOfTheEssentialWikipediaSaysWhyAndCanBeTriedAgain() {
        show(UpdatesScreenState(listOf(irun), januaryEssential(DownloadState.Failed(DownloadProblem.DAMAGED))))

        composeRule.onNodeWithText("La Wikipedia esencial ha llegado dañada", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Actualizar").performClick()
        assertEquals(listOf("update the essential Wikipedia"), requested)
    }

    private fun januaryEssential(download: DownloadState? = null) =
        EssentialWikipediaStatus.Newer(essentialWikipedia(generatedOn = "2027-01-02"), download)

    private fun checkedOn(dataVersion: String) = UpdateCheck.Checked(municipalityList().copy(dataVersion = dataVersion))

    private fun checkedUpdates(dataVersion: String) = UpdatesState(check = checkedOn(dataVersion))

    private fun show(
        state: UpdatesScreenState,
        updates: UpdatesState = UpdatesState(),
    ) {
        composeRule.setContent {
            UpdatesContent(
                state.copy(municipalityUpdates = updates),
                UpdatesActions(
                    onCheckForUpdates = { requested += "check" },
                    onUpdate = { requested += "update ${it.id}" },
                    onUpdateEssentialWikipedia = { requested += "update the essential Wikipedia" },
                ),
            )
        }
    }
}
