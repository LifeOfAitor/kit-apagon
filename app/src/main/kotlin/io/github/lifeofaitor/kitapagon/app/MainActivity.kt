package io.github.lifeofaitor.kitapagon.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.lifeofaitor.kitapagon.app.about.AboutScreen
import io.github.lifeofaitor.kitapagon.app.about.AboutTexts
import io.github.lifeofaitor.kitapagon.app.dialer.EMERGENCY_NUMBER
import io.github.lifeofaitor.kitapagon.app.dialer.PhoneDialer
import io.github.lifeofaitor.kitapagon.app.home.HomeScreen
import io.github.lifeofaitor.kitapagon.app.navigation.AppScreens
import io.github.lifeofaitor.kitapagon.app.navigation.HomeNavigation
import io.github.lifeofaitor.kitapagon.app.navigation.KitApagonNavigation
import io.github.lifeofaitor.kitapagon.app.navigation.MapNavigation
import io.github.lifeofaitor.kitapagon.app.navigation.MunicipalityScreens
import io.github.lifeofaitor.kitapagon.app.navigation.MyMunicipalitiesNavigation
import io.github.lifeofaitor.kitapagon.app.navigation.ReadingScreens
import io.github.lifeofaitor.kitapagon.app.navigation.SupportScreens
import io.github.lifeofaitor.kitapagon.core.ui.language.currentLanguage
import io.github.lifeofaitor.kitapagon.core.ui.language.languageConfigurationOf
import io.github.lifeofaitor.kitapagon.core.ui.theme.KitApagonTheme
import io.github.lifeofaitor.kitapagon.feature.guide.BatteryTipsScreen
import io.github.lifeofaitor.kitapagon.feature.guide.GuideScreen
import io.github.lifeofaitor.kitapagon.feature.guide.GuideTexts
import io.github.lifeofaitor.kitapagon.feature.map.MapScreen
import io.github.lifeofaitor.kitapagon.feature.map.MapViewModel
import io.github.lifeofaitor.kitapagon.feature.mesh.MeshRoute
import io.github.lifeofaitor.kitapagon.feature.packages.ChooseMunicipalityScreen
import io.github.lifeofaitor.kitapagon.feature.packages.ChooseMunicipalityViewModel
import io.github.lifeofaitor.kitapagon.feature.packages.MyMunicipalitiesScreen
import io.github.lifeofaitor.kitapagon.feature.packages.MyMunicipalitiesViewModel
import io.github.lifeofaitor.kitapagon.feature.packages.UpdatesScreen
import io.github.lifeofaitor.kitapagon.feature.packages.UpdatesViewModel
import io.github.lifeofaitor.kitapagon.feature.wikipedia.WikipediaScreen
import io.github.lifeofaitor.kitapagon.feature.wikipedia.WikipediaViewModel
import kotlinx.coroutines.Dispatchers

class MainActivity : ComponentActivity() {
    private val meshSession get() = (application as KitApagonApplication).container.meshSession

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        applyOverrideConfiguration(languageConfigurationOf(newBase.resources.configuration.locales))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Where Android draws the navigation bar with a colour, it is the one of the screens (decision 0030).
        val background = getColor(R.color.window_background)
        enableEdgeToEdge(navigationBarStyle = SystemBarStyle.auto(background, background))
        val appContainer = (application as KitApagonApplication).container
        val phoneDialer = PhoneDialer(activityContext = this)
        setContent { KitApagonTheme { KitApagonNavigation(appScreens(appContainer, phoneDialer)) } }
    }

    // The mesh searches more while the app is shown, and on Android 10 and 11 only then (decision 0020).
    override fun onStart() {
        super.onStart()
        meshSession.setAppOpen(true)
    }

    override fun onStop() {
        meshSession.setAppOpen(false)
        super.onStop()
    }

    private fun appScreens(
        appContainer: AppContainer,
        phoneDialer: PhoneDialer,
    ) = AppScreens(
        home = { navigation -> HomeRoute(phoneDialer, navigation) },
        map = { navigation -> MapRoute(appContainer, phoneDialer, navigation) },
        municipalities =
            MunicipalityScreens(
                choose = { onInstalled -> ChooseMunicipalityRoute(appContainer, onInstalled) },
                mine = { navigation -> MyMunicipalitiesRoute(appContainer, navigation) },
            ),
        reading =
            ReadingScreens(
                guide = { GuideScreen(GuideTexts(assets, currentLanguage())) },
                batteryTips = { BatteryTipsScreen(GuideTexts(assets, currentLanguage())) },
                wikipedia = { WikipediaRoute(appContainer) },
            ),
        mesh = { MeshRoute(appContainer.meshSession) },
        support =
            SupportScreens(
                updates = { UpdatesRoute(appContainer) },
                about = { AboutScreen(AboutTexts(assets, currentLanguage()), BuildConfig.VERSION_NAME) },
            ),
    )
}

@Composable
private fun MapRoute(
    appContainer: AppContainer,
    phoneDialer: PhoneDialer,
    navigation: MapNavigation,
) {
    MapScreen(
        viewModel =
            viewModel {
                MapViewModel(
                    appContainer.installedPackages,
                    Dispatchers.IO,
                    createSavedStateHandle(),
                    appContainer.installedPackagesChanges,
                    appContainer.shownMunicipality.id,
                )
            },
        onCallPhone = phoneDialer::openDialer,
        onChooseMunicipality = navigation.onChooseMunicipality,
        onOpenMunicipalities = navigation.onOpenMunicipalities,
    )
}

// The municipality just installed is the one the person wants to see.
@Composable
private fun ChooseMunicipalityRoute(
    appContainer: AppContainer,
    onInstalled: () -> Unit,
) {
    ChooseMunicipalityScreen(
        viewModel =
            viewModel {
                ChooseMunicipalityViewModel(
                    appContainer.municipalityListLoader,
                    appContainer.provinceDetailsLoader,
                    appContainer.packageDownloads,
                    Dispatchers.IO,
                )
            },
        onInstalled = { id ->
            appContainer.shownMunicipality.show(id)
            onInstalled()
        },
        networkAccess = appContainer.networkAccess,
    )
}

@Composable
private fun MyMunicipalitiesRoute(
    appContainer: AppContainer,
    navigation: MyMunicipalitiesNavigation,
) {
    MyMunicipalitiesScreen(
        viewModel =
            viewModel {
                MyMunicipalitiesViewModel(appContainer.myMunicipalitiesSources, Dispatchers.IO)
            },
        onShown = navigation.onShown,
        onAddMunicipality = navigation.onAddMunicipality,
        networkAccess = appContainer.networkAccess,
    )
}

// The municipalities and the essential Wikipedia, updated only when the person asks (decisions 0017 and 0022).
@Composable
private fun UpdatesRoute(appContainer: AppContainer) {
    UpdatesScreen(
        viewModel =
            viewModel {
                UpdatesViewModel(
                    appContainer.installedPackages::list,
                    appContainer.installedPackagesChanges,
                    appContainer.updateSources,
                    Dispatchers.IO,
                )
            },
        networkAccess = appContainer.networkAccess,
    )
}

@Composable
private fun HomeRoute(
    phoneDialer: PhoneDialer,
    navigation: HomeNavigation,
) {
    var isDialerUnavailable by rememberSaveable { mutableStateOf(false) }
    HomeScreen(
        isDialerUnavailable = isDialerUnavailable,
        onCallEmergencyNumber = { isDialerUnavailable = !phoneDialer.openDialer(EMERGENCY_NUMBER) },
        navigation = navigation,
    )
}

// The newest essential Wikipedia on the phone: the one the app carries or the one downloaded (decision 0022).
@Composable
private fun WikipediaRoute(appContainer: AppContainer) {
    WikipediaScreen(
        viewModel =
            viewModel {
                WikipediaViewModel(
                    { appContainer.essentialWikipedias.newest().source },
                    Dispatchers.IO,
                    createSavedStateHandle(),
                )
            },
    )
}
