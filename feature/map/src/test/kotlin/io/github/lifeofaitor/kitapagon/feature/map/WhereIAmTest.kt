package io.github.lifeofaitor.kitapagon.feature.map

import io.github.lifeofaitor.kitapagon.core.packageformat.GeographicBounds
import io.github.lifeofaitor.kitapagon.core.packageformat.GeographicPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhereIAmTest {
    private val inside = MyPosition(GeographicPoint(latitude = 40.42, longitude = -3.70), 10f, 0)
    private val outside = MyPosition(GeographicPoint(latitude = 41.39, longitude = 2.17), 10f, 0)
    private val mapArea = GeographicBounds(west = -3.9, south = 40.3, east = -3.5, north = 40.6)

    @Test
    fun saysNothingWhileItIsOff() {
        assertEquals(WhereIAm.Off, whereIAm(isOn = false, position = inside))
    }

    @Test
    fun asksForThePermissionBeforeAnythingElse() {
        assertEquals(WhereIAm.PermissionMissing, whereIAm(permission = LocationPermission.NONE, isLocationOn = false))
    }

    @Test
    fun explainsThatTheApproximateLocationIsNotEnough() {
        assertEquals(WhereIAm.OnlyApproximate, whereIAm(permission = LocationPermission.APPROXIMATE))
    }

    @Test
    fun asksToSwitchTheLocationOnEvenWithAnEarlierPosition() {
        assertEquals(WhereIAm.LocationSwitchedOff, whereIAm(isLocationOn = false, position = inside))
    }

    @Test
    fun searchesUntilThereIsAPositionSayingHowManySatellitesTheGpsHears() {
        assertEquals(
            WhereIAm.Searching(satellitesHeard = 3, isTakingLong = true),
            whereIAm(search = Search(position = null, satellitesHeard = 3, isTakingLong = true)),
        )
    }

    @Test
    fun keepsTheScreenOnOnlyWhileASearchIsNotTakingLong() {
        assertTrue(WhereIAm.Searching(satellitesHeard = 0, isTakingLong = false).keepsTheScreenOn)
        assertFalse(WhereIAm.Searching(satellitesHeard = 5, isTakingLong = true).keepsTheScreenOn)
        assertFalse(WhereIAm.Found(inside, isOnTheMap = true).keepsTheScreenOn)
        assertFalse(WhereIAm.Off.keepsTheScreenOn)
        assertFalse(WhereIAm.LocationSwitchedOff.keepsTheScreenOn)
    }

    @Test
    fun saysWhetherThePositionIsOnTheMapOfTheMunicipality() {
        assertEquals(WhereIAm.Found(inside, isOnTheMap = true), whereIAm(position = inside))
        assertEquals(WhereIAm.Found(outside, isOnTheMap = false), whereIAm(position = outside))
    }

    private fun whereIAm(
        isOn: Boolean = true,
        permission: LocationPermission = LocationPermission.PRECISE,
        isLocationOn: Boolean = true,
        position: MyPosition? = null,
        search: Search = Search(position, satellitesHeard = 0, isTakingLong = false),
    ) = WhereIAm.of(isOn, permission, isLocationOn, search, mapArea)
}
