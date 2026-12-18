package io.github.lifeofaitor.kitapagon.app.about

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.language.AppLanguage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AboutScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val texts = AboutTexts(ApplicationProvider.getApplicationContext<Context>().assets, AppLanguage.SPANISH)

    @Test
    fun showsTheVersionTheLegalNoticeOfTheGplAndHowToContact() {
        show()

        composeRule.onNodeWithText("Kit Apagón, versión 0.1.0").assertIsDisplayed()
        composeRule.onNodeWithText("SIN NINGUNA GARANTÍA", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Contacto: kitapagon.app@gmail.com").assertIsDisplayed()
    }

    @Test
    fun opensThePrivacyPolicyAndBackReturnsToTheList() {
        show()

        composeRule.onNodeWithText("Privacidad").performScrollTo().performClick()
        waitForText("Política de privacidad de Kit Apagón")
        composeRule.onNodeWithText("Política de privacidad de Kit Apagón").assertIsDisplayed()
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        composeRule.onNodeWithText("Acerca de").assertIsDisplayed()
    }

    @Test
    fun showsTheComponentsOfALicenseWithTheirNoticesAndItsText() {
        show()

        composeRule.onNodeWithText("Licencias de terceros").performScrollTo().performClick()
        waitForText("BSD-2-Clause")
        composeRule.onNode(hasText("BSD-2-Clause") and hasText("3 componentes")).assertIsDisplayed().performClick()
        waitForText("MapLibre Android (OpenGL ES)")

        composeRule.onNodeWithText("MapLibre Android (OpenGL ES)").assertIsDisplayed()
        composeRule.onNodeWithText("Copyright (c) 2021 MapLibre contributors", substring = true).assertIsDisplayed()
        scrollToText("Luben Karavelov").assertIsDisplayed()
        scrollToText("Texto de la licencia").assertIsDisplayed()
    }

    @Test
    fun namesTheSourcesOfTheData() {
        show()

        composeRule.onNodeWithText("Fuentes de los datos").performScrollTo().performClick()

        composeRule.onNodeWithText("© colaboradores de OpenStreetMap", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("www.ine.es", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("CC BY-SA 4.0", substring = true).performScrollTo().assertIsDisplayed()
    }

    // The list builds its lines as it scrolls, so a line further down exists only once the list reaches it.
    private fun scrollToText(text: String): SemanticsNodeInteraction {
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(text, substring = true))
        return composeRule.onNodeWithText(text, substring = true)
    }

    // The sections read their texts away from the main thread, as a person sees "Cargando…" for a moment.
    private fun waitForText(text: String) {
        composeRule.waitUntil(
            timeoutMillis = 5_000,
        ) { composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun show() {
        composeRule.setContent { AboutScreen(texts, versionName = "0.1.0") }
    }
}
