package io.github.lifeofaitor.kitapagon.feature.map

import io.github.lifeofaitor.kitapagon.core.packageformat.GeographicBounds

/** What the map says about where the phone is (decision 0025). */
internal sealed interface WhereIAm {
    /** The search stops if the screen goes off by itself, so it stays on while searching, but not for ever. */
    val keepsTheScreenOn: Boolean get() = this is Searching && !isTakingLong

    data object Off : WhereIAm

    data object PermissionMissing : WhereIAm

    /** Android 12 lets people grant only the approximate location, kilometres off: useless on the map of a town. */
    data object OnlyApproximate : WhereIAm

    data object LocationSwitchedOff : WhereIAm

    /**
     * No position yet. The satellites the GPS hears tell a slow search, under a roof, from a GPS that hears nothing
     * at all.
     */
    data class Searching(
        val satellitesHeard: Int,
        val isTakingLong: Boolean,
    ) : WhereIAm

    data class Found(
        val position: MyPosition,
        val isOnTheMap: Boolean,
    ) : WhereIAm

    companion object {
        fun of(
            isOn: Boolean,
            permission: LocationPermission,
            isLocationOn: Boolean,
            search: Search,
            mapArea: GeographicBounds,
        ): WhereIAm =
            when {
                !isOn -> Off
                permission == LocationPermission.NONE -> PermissionMissing
                permission == LocationPermission.APPROXIMATE -> OnlyApproximate
                !isLocationOn -> LocationSwitchedOff
                search.position == null -> Searching(search.satellitesHeard, search.isTakingLong)
                else -> Found(search.position, search.position.point in mapArea)
            }
    }
}

/** What a search has so far: the best position, if any, the satellites the GPS hears and whether it is taking long. */
internal data class Search(
    val position: MyPosition?,
    val satellitesHeard: Int,
    val isTakingLong: Boolean,
) {
    companion object {
        /** How every search starts, so none shows what an earlier one found. */
        val NOTHING_YET = Search(position = null, satellitesHeard = 0, isTakingLong = false)
    }
}

/** How much of the location of the phone the app may read. */
internal enum class LocationPermission { NONE, APPROXIMATE, PRECISE }
