package io.github.lifeofaitor.kitapagon.feature.wikipedia

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.packagedownload.WikipediaPackageStorage
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WikipediaPackagesScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val downloads = FakePackageDownloads()
    private val places by lazy { TestPlaces(temporaryFolder.root) }

    @Test
    fun listsThePackagesByCollectionWithWhatEachTakesAndWhoSeesTheDownload() {
        show()

        composeRule
            .onNodeWithText(
                "Kiwix y de sus réplicas, que ven la dirección IP",
                substring = true,
            ).assertIsDisplayed()
        scrollToText("Medicina").assertIsDisplayed()
        scrollToText("Sin imágenes · 171 MB · octubre de 2026").assertIsDisplayed()
        scrollToText("Con imágenes · 469 MB · octubre de 2026").assertIsDisplayed()
        scrollToText("Sin imágenes · 13,3 GB · octubre de 2026").assertIsDisplayed()
    }

    @Test
    fun aDownloadAsksWhetherToUseTheMobileDataAndStartsWithAWifiOnly() {
        show()

        scrollToText("Sin imágenes · 171 MB · octubre de 2026")
        composeRule.onAllNodesWithText("Descargar")[0].performClick()
        waitForText("Usar también datos móviles")
        composeRule.onNodeWithText("Si no lo marcas, solo se descarga con Wi-Fi.").assertIsDisplayed()
        composeRule.onAllNodesWithText("Descargar").let { it[it.fetchSemanticsNodes().size - 1] }.performClick()

        composeRule.waitUntil { downloads.started.isNotEmpty() }
        assertEquals(listOf(Triple(MEDICINE, WikipediaPackageVolumes.PHONE, false)), downloads.started)
    }

    @Test
    fun withACardTheDownloadOffersBothPlacesWithTheirRoom() {
        places.cardFreeBytes = 32_000_000_000
        show()

        scrollToText("Sin imágenes · 171 MB · octubre de 2026")
        composeRule.onAllNodesWithText("Descargar")[0].performClick()

        waitForText("Dónde guardarlo")
        composeRule.onNodeWithText("Memoria del móvil: 50,0 GB libres").assertIsDisplayed()
        composeRule.onNodeWithText("Tarjeta SD: 32,0 GB libres").assertIsDisplayed()
    }

    @Test
    fun whatDoesNotFitCannotBeStarted() {
        places.phoneFreeBytes = WikipediaPackageStorage.RESERVED_BYTES
        show()

        scrollToText("Sin imágenes · 171 MB · octubre de 2026")
        composeRule.onAllNodesWithText("Descargar")[0].performClick()

        waitForText("No cabe", substring = true)
        composeRule.onAllNodesWithText("Descargar").let { it[it.fetchSemanticsNodes().size - 1] }.assertIsNotEnabled()
    }

    @Test
    fun showsTheProgressAndTheProblemsOfEachDownload() {
        downloads.states.value =
            mapOf(
                "wikipedia_es_medicine_nopic_2026-10.zim" to PackageDownloadState.Running(76_950_000, 171_000_000),
                "wikipedia_es_medicine_maxi_2026-10.zim" to PackageDownloadState.Failed(PackageProblem.NO_CONNECTION),
            )
        show()

        scrollToText("Descargando: 45 % de 171 MB.").assertIsDisplayed()
        composeRule.onNodeWithText("Cancelar").performClick()
        assertEquals(listOf(MEDICINE), downloads.cancelled)
        scrollToText("Se cortó la conexión. Si lo intentas otra vez, sigue desde donde iba.").assertIsDisplayed()
        scrollToText("Reintentar").assertIsDisplayed()
    }

    @Test
    fun aPackageOnThePhoneIsDeletedAfterAskingFirst() {
        val installed = places.installed(MEDICINE)
        show()

        waitForText("En el móvil")
        composeRule.onNodeWithText("Sin imágenes · 171 MB · octubre de 2026 · Memoria del móvil").assertIsDisplayed()
        composeRule.onNodeWithText("Borrar").performClick()
        waitForText("¿Borrar Medicina?")
        composeRule.onAllNodesWithText("Borrar").let { it[it.fetchSemanticsNodes().size - 1] }.performClick()

        composeRule.waitUntil { !installed.file.exists() }
        composeRule.waitUntil { composeRule.onAllNodesWithText("En el móvil").fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun saysWhenTheListCannotBeRead() {
        show(catalogue = null)

        waitForText("No se pudo leer la lista de paquetes. Comprueba la conexión.")
        composeRule.onNodeWithText("Reintentar").assertIsDisplayed()
    }

    private fun show(
        catalogue: List<io.github.lifeofaitor.kitapagon.core.packageformat.KiwixCollection>? = TEST_CATALOGUE,
    ) {
        val viewModel = WikipediaPackagesViewModel({ catalogue }, places.storage, downloads, Dispatchers.IO)
        composeRule.setContent { WikipediaPackagesScreen(viewModel) }
    }

    // The list builds its lines as it scrolls; it waits for the catalogue, read away from the main thread.
    private fun scrollToText(text: String): SemanticsNodeInteraction {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Para descargar").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Leyendo la lista de paquetes…").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(text))
        return composeRule.onNodeWithText(text)
    }

    private fun waitForText(
        text: String,
        substring: Boolean = false,
    ) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
