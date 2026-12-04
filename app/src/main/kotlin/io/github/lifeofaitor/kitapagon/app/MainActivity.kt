package io.github.lifeofaitor.kitapagon.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import io.github.lifeofaitor.kitapagon.core.ui.theme.KitApagonTheme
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
import io.github.lifeofaitor.kitapagon.feature.wikipedia.PackageWikipediaSource
import io.github.lifeofaitor.kitapagon.feature.wikipedia.WikipediaPackagesScreen
import io.github.lifeofaitor.kitapagon.feature.wikipedia.WikipediaPackagesViewModel
import io.github.lifeofaitor.kitapagon.feature.wikipedia.WikipediaScreen
import io.github.lifeofaitor.kitapagon.feature.wikipedia.WikipediaViewModel
import kotlinx.coroutines.Dispatchers

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as KitApagonApplication).container
        val phoneDialer = PhoneDialer(activityContext = this)
        setContent { KitApagonTheme { KitApagonNavigation(appScreens(appContainer, phoneDialer)) } }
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
                guide = { GuideRoute(GuideTexts(assets), phoneDialer) },
                wikipedia = { onOpenPackages -> WikipediaRoute(appContainer, onOpenPackages) },
                wikipediaPackages = { WikipediaPackagesRoute(appContainer) },
            ),
        mesh = { MeshScreenRoute(appContainer, phoneDialer) },
        support =
            SupportScreens(
                updates = { UpdatesRoute(appContainer) },
                about = { AboutScreen(AboutTexts(assets), BuildConfig.VERSION_NAME) },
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

@Composable
private fun GuideRoute(
    texts: GuideTexts,
    phoneDialer: PhoneDialer,
) {
    var isDialerUnavailable by rememberSaveable { mutableStateOf(false) }
    GuideScreen(
        texts = texts,
        isDialerUnavailable = isDialerUnavailable,
        onCallEmergencyNumber = { isDialerUnavailable = !phoneDialer.openDialer(EMERGENCY_NUMBER) },
    )
}

@Composable
private fun MeshScreenRoute(
    appContainer: AppContainer,
    phoneDialer: PhoneDialer,
) {
    var isDialerUnavailable by rememberSaveable { mutableStateOf(false) }
    MeshRoute(
        session = appContainer.meshSession,
        isDialerUnavailable = isDialerUnavailable,
        onCallEmergencyNumber = { isDialerUnavailable = !phoneDialer.openDialer(EMERGENCY_NUMBER) },
    )
}

// The newest essential Wikipedia on the phone, then the packages downloaded from Kiwix (decision 0022).
@Composable
private fun WikipediaRoute(
    appContainer: AppContainer,
    onOpenPackages: () -> Unit,
) {
    WikipediaScreen(
        viewModel =
            viewModel {
                WikipediaViewModel(
                    {
                        listOf(appContainer.essentialWikipedias.newest().source) +
                            appContainer.wikipediaPackageStorage().installed().map(::PackageWikipediaSource)
                    },
                    Dispatchers.IO,
                )
            },
        onOpenPackages = onOpenPackages,
    )
}

// The optional packages of the Wikipedia, offered by the signed index (decision 0022).
@Composable
private fun WikipediaPackagesRoute(appContainer: AppContainer) {
    WikipediaPackagesScreen(
        viewModel =
            viewModel {
                WikipediaPackagesViewModel(
                    appContainer.wikipediaCatalogue,
                    appContainer.wikipediaPackageStorage,
                    appContainer.wikipediaPackageDownloads,
                    Dispatchers.IO,
                )
            },
    )
}
