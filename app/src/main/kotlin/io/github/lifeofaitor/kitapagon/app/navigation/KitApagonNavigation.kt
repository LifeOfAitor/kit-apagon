package io.github.lifeofaitor.kitapagon.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay

/** The screens of the app; each one gets only the ways out it needs. */
class AppScreens(
    val home: @Composable (HomeNavigation) -> Unit,
    val map: @Composable (MapNavigation) -> Unit,
    val municipalities: MunicipalityScreens,
    val reading: ReadingScreens,
    val mesh: @Composable () -> Unit,
    val support: SupportScreens,
)

/**
 * The screens that look after the app rather than help in an emergency: the updates of the downloaded data and the
 * legal notices. Both open from the home screen, after what is needed in an emergency.
 */
class SupportScreens(
    val updates: @Composable () -> Unit,
    val about: @Composable () -> Unit,
)

/**
 * The texts to read without a connection: the guide, with its official sources, the battery tips and the essential
 * Wikipedia, which have none.
 */
class ReadingScreens(
    val guide: @Composable () -> Unit,
    val batteryTips: @Composable () -> Unit,
    val wikipedia: @Composable () -> Unit,
)

/**
 * Screens of the app and how to move between them (Navigation 3, decision 0010). The screens are
 * parameters so the navigation can be tested without MapLibre.
 */
@Composable
fun KitApagonNavigation(
    screens: AppScreens,
    modifier: Modifier = Modifier,
) {
    val backStack = rememberAppBackStack()
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { backStack.removeLastUnlessOnlyHomeRemains() },
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        entryProvider = { destination -> NavEntry(destination) { backStack.ScreenOf(destination, screens) } },
    )
}

@Composable
private fun SnapshotStateList<AppDestination>.ScreenOf(
    destination: AppDestination,
    screens: AppScreens,
) {
    when (destination) {
        AppDestination.HOME -> screens.home(homeNavigation())

        AppDestination.MAP -> screens.map(mapNavigation())

        // Once installed, the map shows the new municipality.
        AppDestination.CHOOSE_MUNICIPALITY -> screens.municipalities.choose { returnToTheMap() }

        AppDestination.MY_MUNICIPALITIES -> screens.municipalities.mine(myMunicipalitiesNavigation())

        AppDestination.GUIDE -> screens.reading.guide()

        AppDestination.BATTERY_TIPS -> screens.reading.batteryTips()

        AppDestination.MESH -> screens.mesh()

        AppDestination.WIKIPEDIA -> screens.reading.wikipedia()

        AppDestination.UPDATES -> screens.support.updates()

        AppDestination.ABOUT -> screens.support.about()
    }
}

// Saved by name, so the open screens survive a screen rotation or the system closing the app.
@Composable
private fun rememberAppBackStack(): SnapshotStateList<AppDestination> =
    rememberSaveable(
        saver =
            listSaver(
                save = { backStack -> backStack.map { destination -> destination.name } },
                restore = { names -> names.map(AppDestination::valueOf).toMutableStateList() },
            ),
    ) { mutableStateListOf(AppDestination.HOME) }

/** The screens to choose municipalities and to manage the ones installed, both opened from the map. */
class MunicipalityScreens(
    val choose: @Composable (onInstalled: () -> Unit) -> Unit,
    val mine: @Composable (MyMunicipalitiesNavigation) -> Unit,
)

/** Where the home screen can go. */
class HomeNavigation(
    val reading: ReadingNavigation,
    val onOpenMap: () -> Unit,
    val onOpenMesh: () -> Unit,
    val onOpenUpdates: () -> Unit,
    val onOpenAbout: () -> Unit,
)

/** The texts the home screen opens, as in [ReadingScreens]. */
class ReadingNavigation(
    val onOpenGuide: () -> Unit,
    val onOpenBatteryTips: () -> Unit,
    val onOpenWikipedia: () -> Unit,
)

/** Where the map screen can go. */
class MapNavigation(
    val onChooseMunicipality: () -> Unit,
    val onOpenMunicipalities: () -> Unit,
)

/** Where the list of municipalities can go. */
class MyMunicipalitiesNavigation(
    val onShown: () -> Unit,
    val onAddMunicipality: () -> Unit,
)

private fun SnapshotStateList<AppDestination>.homeNavigation() =
    HomeNavigation(
        reading =
            ReadingNavigation(
                onOpenGuide = { add(AppDestination.GUIDE) },
                onOpenBatteryTips = { add(AppDestination.BATTERY_TIPS) },
                onOpenWikipedia = { add(AppDestination.WIKIPEDIA) },
            ),
        onOpenMap = { add(AppDestination.MAP) },
        onOpenMesh = { add(AppDestination.MESH) },
        onOpenUpdates = { add(AppDestination.UPDATES) },
        onOpenAbout = { add(AppDestination.ABOUT) },
    )

private fun SnapshotStateList<AppDestination>.mapNavigation() =
    MapNavigation(
        onChooseMunicipality = { add(AppDestination.CHOOSE_MUNICIPALITY) },
        onOpenMunicipalities = { add(AppDestination.MY_MUNICIPALITIES) },
    )

private fun SnapshotStateList<AppDestination>.myMunicipalitiesNavigation() =
    MyMunicipalitiesNavigation(
        onShown = { returnToTheMap() },
        onAddMunicipality = { add(AppDestination.CHOOSE_MUNICIPALITY) },
    )

private fun SnapshotStateList<AppDestination>.returnToTheMap() {
    removeAll { it == AppDestination.CHOOSE_MUNICIPALITY || it == AppDestination.MY_MUNICIPALITIES }
}

private fun SnapshotStateList<AppDestination>.removeLastUnlessOnlyHomeRemains() {
    if (size > 1) removeAt(lastIndex)
}
