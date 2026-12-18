package io.github.lifeofaitor.kitapagon.feature.map

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import io.github.lifeofaitor.kitapagon.core.packageformat.PlaceCategory
import io.github.lifeofaitor.kitapagon.core.ui.theme.MarkerPalette

/**
 * How each place category looks. The colour is never the only cue: every category also has its own
 * icon and name, for people who do not distinguish colours.
 */
data class PlaceCategoryAppearance(
    @param:StringRes val singularName: Int,
    @param:StringRes val pluralName: Int,
    @param:DrawableRes val icon: Int,
    val markerColor: Color,
    /** Lower numbers win when markers overlap on the map. */
    val mapPriority: Int,
)

fun PlaceCategory.appearance(): PlaceCategoryAppearance =
    when (this) {
        PlaceCategory.HEALTH_CENTRE -> HealthCentreAppearance
        PlaceCategory.ASSEMBLY_POINT -> AssemblyPointAppearance
        PlaceCategory.DEFIBRILLATOR -> DefibrillatorAppearance
        PlaceCategory.PHARMACY -> PharmacyAppearance
        PlaceCategory.FIRE_STATION -> FireStationAppearance
        PlaceCategory.POLICE -> PoliceAppearance
        PlaceCategory.DRINKING_WATER -> DrinkingWaterAppearance
    }

private val HealthCentreAppearance =
    PlaceCategoryAppearance(
        R.string.place_health_centre,
        R.string.places_health_centres,
        R.drawable.place_icon_health_centre,
        markerColor = MarkerPalette.red,
        mapPriority = 0,
    )

private val AssemblyPointAppearance =
    PlaceCategoryAppearance(
        R.string.place_assembly_point,
        R.string.places_assembly_points,
        R.drawable.place_icon_assembly_point,
        markerColor = MarkerPalette.teal,
        mapPriority = 1,
    )

private val DefibrillatorAppearance =
    PlaceCategoryAppearance(
        R.string.place_defibrillator,
        R.string.places_defibrillators,
        R.drawable.place_icon_defibrillator,
        markerColor = MarkerPalette.pink,
        mapPriority = 2,
    )

private val PharmacyAppearance =
    PlaceCategoryAppearance(
        R.string.place_pharmacy,
        R.string.places_pharmacies,
        R.drawable.place_icon_pharmacy,
        markerColor = MarkerPalette.green,
        mapPriority = 3,
    )

private val FireStationAppearance =
    PlaceCategoryAppearance(
        R.string.place_fire_station,
        R.string.places_fire_stations,
        R.drawable.place_icon_fire_station,
        markerColor = MarkerPalette.orange,
        mapPriority = 4,
    )

private val PoliceAppearance =
    PlaceCategoryAppearance(
        R.string.place_police,
        R.string.places_police,
        R.drawable.place_icon_police,
        markerColor = MarkerPalette.indigo,
        mapPriority = 5,
    )

private val DrinkingWaterAppearance =
    PlaceCategoryAppearance(
        R.string.place_drinking_water,
        R.string.places_drinking_water,
        R.drawable.place_icon_drinking_water,
        markerColor = MarkerPalette.blue,
        mapPriority = 6,
    )
