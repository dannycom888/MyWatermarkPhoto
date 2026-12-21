package com.dannycom888.mywatermarkphoto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoTest {
    // Warehouse: 155 E 9th Ave, Runnemede NJ approx
    private val whLat = 39.8503
    private val whLon = -75.0696

    @Test
    fun haversineSamePointIsZero() {
        assertEquals(0.0, Geo.haversineMeters(whLat, whLon, whLat, whLon), 0.001)
    }

    @Test
    fun haversineKnownDistance() {
        // ~1 degree of latitude ≈ 111,195 m
        val d = Geo.haversineMeters(39.0, -75.0, 40.0, -75.0)
        assertTrue(d in 110_000.0..112_500.0)
    }

    @Test
    fun nearestPlaceWithinRadius() {
        val places = listOf(SavedPlace(whLat, whLon, "155 E. 9th Ave", 1L))
        // ~50 m north
        val found = Geo.nearestPlace(places, whLat + 0.00045, whLon)
        assertEquals("155 E. 9th Ave", found?.address)
    }

    @Test
    fun nearestPlaceOutsideRadiusIsNull() {
        val places = listOf(SavedPlace(whLat, whLon, "155 E. 9th Ave", 1L))
        // ~1 km north
        assertNull(Geo.nearestPlace(places, whLat + 0.009, whLon))
    }

    @Test
    fun nearestPlacePicksClosest() {
        val places = listOf(
            SavedPlace(whLat + 0.001, whLon, "farther", 1L),
            SavedPlace(whLat + 0.0002, whLon, "closer", 1L),
        )
        assertEquals("closer", Geo.nearestPlace(places, whLat, whLon)?.address)
    }

    @Test
    fun upsertInsertsNewPlace() {
        val updated = Geo.upsertPlace(emptyList(), whLat, whLon, "155 E. 9th Ave", 100L)
        assertEquals(1, updated.size)
        assertEquals("155 E. 9th Ave", updated[0].address)
    }

    @Test
    fun upsertUpdatesExistingWithinRadius() {
        val places = listOf(SavedPlace(whLat, whLon, "old", 1L))
        val updated = Geo.upsertPlace(places, whLat + 0.0004, whLon, "new", 200L)
        assertEquals(1, updated.size)
        assertEquals("new", updated[0].address)
        assertEquals(200L, updated[0].updatedAtMs)
    }

    @Test
    fun upsertAddsSecondPlaceWhenFar() {
        val places = listOf(SavedPlace(whLat, whLon, "warehouse", 1L))
        val updated = Geo.upsertPlace(places, whLat + 0.05, whLon, "home", 200L)
        assertEquals(2, updated.size)
    }

    @Test
    fun upsertIgnoresBlankAddress() {
        val places = listOf(SavedPlace(whLat, whLon, "warehouse", 1L))
        assertEquals(places, Geo.upsertPlace(places, whLat, whLon, "  ", 200L))
    }

    @Test
    fun formatCoordsNorthWest() {
        assertEquals("39.8503° N, 75.0696° W", Geo.formatCoords(whLat, whLon))
    }

    @Test
    fun formatCoordsSouthEast() {
        assertEquals("33.8600° S, 151.2100° E", Geo.formatCoords(-33.86, 151.21))
    }

    @Test
    fun isCoordsTextDetectsAutoString() {
        assertTrue(Geo.isCoordsText(Geo.formatCoords(whLat, whLon), whLat, whLon))
    }

    @Test
    fun resolverFixedModeAlwaysWins() {
        val places = listOf(SavedPlace(whLat, whLon, "GPS place", 1L))
        val text = resolveAddressText(
            LocationMode.FIXED, "155 E. 9th Ave", "edited", whLat, whLon, places, "last",
        )
        assertEquals("155 E. 9th Ave", text)
    }

    @Test
    fun resolverFixedBlankFallsBackToAuto() {
        val places = listOf(SavedPlace(whLat, whLon, "GPS place", 1L))
        val text = resolveAddressText(
            LocationMode.FIXED, "  ", null, whLat, whLon, places, "last",
        )
        assertEquals("GPS place", text)
    }

    @Test
    fun resolverEditedTextWinsInAuto() {
        val places = listOf(SavedPlace(whLat, whLon, "GPS place", 1L))
        val text = resolveAddressText(
            LocationMode.AUTO, "", "my edit", whLat, whLon, places, "last",
        )
        assertEquals("my edit", text)
    }

    @Test
    fun resolverAutoMatchesSavedPlaceThenCoords() {
        val places = listOf(SavedPlace(whLat, whLon, "GPS place", 1L))
        assertEquals(
            "GPS place",
            resolveAddressText(LocationMode.AUTO, "", null, whLat, whLon, places, "last"),
        )
        assertEquals(
            Geo.formatCoords(whLat + 0.05, whLon),
            resolveAddressText(LocationMode.AUTO, "", null, whLat + 0.05, whLon, places, "last"),
        )
    }

    @Test
    fun freshFixAcceptsRecentRejectsStale() {
        val now = 1_000_000_000L
        assertTrue(Geo.isFreshFix(now - 30_000, now))
        assertTrue(Geo.isFreshFix(now - 120_000, now))
        assertFalse(Geo.isFreshFix(now - 120_001, now))
        assertFalse(Geo.isFreshFix(now - 3_600_000, now)) // an hour old: last night's place
        assertFalse(Geo.isFreshFix(0L, now))
        assertFalse(Geo.isFreshFix(now + 5_000, now)) // clock skew from the future
    }

    @Test
    fun resolverNoFixUsesLastAddress() {
        assertEquals(
            "last",
            resolveAddressText(LocationMode.AUTO, "", null, null, null, emptyList(), "last"),
        )
    }

    @Test
    fun isCoordsLikeDetectsAnyCoordsString() {
        assertTrue(Geo.isCoordsLike(Geo.formatCoords(whLat, whLon)))
        assertTrue(Geo.isCoordsLike("33.8600° S, 151.2100° E"))
        assertFalse(Geo.isCoordsLike("155 E. 9th Ave, Suite J Runnemede, NJ 08078"))
        assertFalse(Geo.isCoordsLike(""))
    }

    @Test
    fun resolverNoFixIgnoresStaleCoordsLastAddress() {
        // A coords string left as "last address" is yesterday's position;
        // before GPS locks it must not pose as the current address.
        assertEquals(
            "",
            resolveAddressText(
                LocationMode.AUTO, "", null, null, null, emptyList(),
                Geo.formatCoords(whLat, whLon),
            ),
        )
    }
}
