package io.github.lifeofaitor.kitapagon.feature.packages

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.packageformat.municipalityList
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class NetworkBlockedWarningTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val noActions =
        ChooseMunicipalityActions(
            onRetryList = {},
            onQueryChange = {},
            onChoose = {},
            onChooseAnother = {},
            onDownload = {},
            onCancelDownload = {},
        )

    @Test
    fun saysThatThePhoneBlocksTheNetworkAndOpensTheSettingsOfTheApp() {
        composeRule.setContent {
            ChooseMunicipalityContent(
                ChooseMunicipalityState(list = ListState.Unavailable(ListProblem.NO_CONNECTION)),
                noActions,
                isNetworkBlocked = true,
            )
        }

        composeRule
            .onNodeWithText(
                "El móvil tiene bloqueada la red para Kit Apagón",
                substring = true,
            ).assertIsDisplayed()
        composeRule.onNodeWithText("Abrir los ajustes").performClick()

        val opened = shadowOf(composeRule.activity).nextStartedActivity
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, opened.action)
        assertEquals("package:${composeRule.activity.packageName}", opened.dataString)
    }

    @Test
    fun theListOfMunicipalitiesAlsoSaysIt() {
        composeRule.setContent {
            MyMunicipalitiesContent(
                MyMunicipalitiesState(municipalities = emptyList()),
                MyMunicipalitiesActions({}, {}, {}, {}, {}),
                isNetworkBlocked = true,
            )
        }

        composeRule
            .onNodeWithText(
                "El móvil tiene bloqueada la red para Kit Apagón",
                substring = true,
            ).assertIsDisplayed()
    }

    @Test
    fun theUpdatesAlsoSayIt() {
        composeRule.setContent {
            UpdatesContent(
                UpdatesScreenState(municipalities = emptyList()),
                UpdatesState(),
                UpdatesActions({}, {}, {}),
                isNetworkBlocked = true,
            )
        }

        composeRule
            .onNodeWithText(
                "El móvil tiene bloqueada la red para Kit Apagón",
                substring = true,
            ).assertIsDisplayed()
    }

    @Test
    fun withTheNetworkAllowedThereIsNoWarning() {
        composeRule.setContent {
            ChooseMunicipalityContent(ChooseMunicipalityState(list = ListState.Ready(municipalityList())), noActions)
        }

        composeRule.onNodeWithText("Abrir los ajustes").assertDoesNotExist()
    }
}
