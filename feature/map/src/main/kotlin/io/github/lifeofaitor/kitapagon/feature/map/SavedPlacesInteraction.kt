package io.github.lifeofaitor.kitapagon.feature.map

import androidx.lifecycle.SavedStateHandle
import io.github.lifeofaitor.kitapagon.core.packageformat.PackageId
import io.github.lifeofaitor.kitapagon.core.packageformat.PlaceCategory

/**
 * Keeps what the person is doing with the places of the municipality [shownId], so that it comes back after Android
 * closes the app to free memory. Android keeps only simple values: the names of the choices, and the source and the
 * identifier of the open place.
 */
internal fun SavedStateHandle.keep(
    shownId: PackageId,
    interaction: PlacesInteraction,
) {
    set(SHOWN_ID, shownId.value)
    set(VIEW_MODE, interaction.viewMode.name)
    set(LIST_CATEGORY, interaction.listCategory?.name)
    set(SELECTED_SOURCE, interaction.selectedPlace?.source?.name)
    set(SELECTED_SOURCE_ID, interaction.selectedPlace?.sourceId)
}

/** What the person was doing with the places of [shown], or null if what was kept is of another municipality. */
internal fun SavedStateHandle.interactionWith(shown: MapScreenState.Ready): PlacesInteraction? {
    if (get<String>(SHOWN_ID) != shown.packageId.value) return null
    val source = get<String>(SELECTED_SOURCE)
    val sourceId = get<String>(SELECTED_SOURCE_ID)
    return PlacesInteraction(
        viewMode = MapViewMode.entries.firstOrNull { it.name == get<String>(VIEW_MODE) } ?: MapViewMode.MAP,
        selectedPlace = shown.places.firstOrNull { it.source.name == source && it.sourceId == sourceId },
        listCategory = PlaceCategory.entries.firstOrNull { it.name == get<String>(LIST_CATEGORY) },
    )
}

private const val SHOWN_ID = "shownId"
private const val VIEW_MODE = "viewMode"
private const val LIST_CATEGORY = "listCategory"
private const val SELECTED_SOURCE = "selectedSource"
private const val SELECTED_SOURCE_ID = "selectedSourceId"
