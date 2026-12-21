package com.mascomow.device

import org.junit.Assert.*
import org.junit.Test

class NearbySearchTest {
    private val murcia = UserLocation(37.9922, -1.1307)
    private val dogs = listOf(
        UserLocation(38.0185, -1.1695), // Toby
        UserLocation(37.9477, -1.1744), // Nala
        UserLocation(37.9996, -1.1005), // Bruno
        UserLocation(37.9340, -1.2100), // Rex
    )
    private val meetups = listOf(
        UserLocation(37.9870, -1.1330), UserLocation(37.9875, -1.1290),
        UserLocation(37.9170, -1.1360), UserLocation(38.0170, -1.1650),
        UserLocation(38.0120, -1.0950), UserLocation(37.9690, -1.2100),
    )

    @Test fun expandingRadiusNeverRemovesDogsOrMeetups() {
        for (points in listOf(dogs, meetups)) {
            var previous = emptySet<UserLocation>()
            for (radius in 1..50) {
                val result = NearbySearch.withinRadius(points, murcia, radius) { it }
                assertTrue("Radio $radius", result.map { it.first }.containsAll(previous))
                assertTrue(result.all { it.second!! <= radius })
                previous = result.map { it.first }.toSet()
            }
            assertEquals(points.toSet(), previous)
        }
    }

    @Test fun reducingThenExpandingRestoresTheOriginalList() {
        val all = NearbySearch.withinRadius(dogs, murcia, 10) { it }
        assertTrue(NearbySearch.withinRadius(dogs, murcia, 1) { it }.isEmpty())
        assertEquals(all, NearbySearch.withinRadius(dogs, murcia, 10) { it })
        assertEquals(4, all.size)
        assertEquals(6, NearbySearch.withinRadius(meetups, murcia, 10) { it }.size)
    }

    @Test fun manualLocationActuallyMovesSearchCenter() {
        val madrid = UserLocation(40.4168, -3.7038)
        assertTrue(NearbySearch.withinRadius(dogs, madrid, 50) { it }.isEmpty())
        assertEquals(4, NearbySearch.withinRadius(dogs, murcia, 50) { it }.size)
        val dogCenter = dogs.first()
        assertEquals(dogCenter, NearbySearch.withinRadius(dogs, dogCenter, 1) { it }.first().first)
    }

    @Test fun noLocationShowsAllWithoutDistances() {
        val result = NearbySearch.withinRadius(dogs, null, 1) { it }
        assertEquals(dogs, result.map { it.first })
        assertTrue(result.all { it.second == null })
    }

    @Test fun distancesAreKilometresAndResultsAreSorted() {
        assertEquals(0.0, NearbySearch.distanceKm(murcia, murcia.latitude, murcia.longitude), 0.00001)
        val madridDistance = NearbySearch.distanceKm(murcia, 40.4168, -3.7038)
        assertTrue(madridDistance in 340.0..360.0)
        val distances = NearbySearch.withinRadius(meetups, murcia, 50) { it }.map { it.second!! }
        assertEquals(distances.sorted(), distances)
    }
}
