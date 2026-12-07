package com.example

import com.example.gps.GeoUtils
import com.example.model.GpsLocationPoint
import com.example.model.TerritoryOwnerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RunWarsLogicTest {

    @Test
    fun testHaversineDistance_KnownPoints() {
        // Distance between SF Ferry Building and Bay Bridge anchorage ~ 1.2km
        val lat1 = 37.7955
        val lon1 = -122.3937
        val lat2 = 37.7900
        val lon2 = -122.3880

        val distance = GeoUtils.haversineDistanceMeters(lat1, lon1, lat2, lon2)
        assertTrue("Distance should be approximately 750-950m", distance in 700.0..1000.0)
    }

    @Test
    fun testFormatPace() {
        // 300 seconds per km = 5'00"/km
        assertEquals("5'00\"", GeoUtils.formatPace(300.0))

        // 324 seconds per km = 5'24"/km
        assertEquals("5'24\"", GeoUtils.formatPace(324.0))

        // Invalid or extreme pace returns --'--"
        assertEquals("--'--\"", GeoUtils.formatPace(0.0))
        assertEquals("--'--\"", GeoUtils.formatPace(4000.0))
    }

    @Test
    fun testFormatDuration() {
        assertEquals("05:30", GeoUtils.formatDuration(330L))
        assertEquals("01:15:20", GeoUtils.formatDuration(4520L))
    }

    @Test
    fun testCalorieEstimation() {
        // ~68 kcal per km
        val calories = GeoUtils.estimateCalories(5.0)
        assertEquals(340, calories)
    }

    @Test
    fun testPrivacyZoneExclusion() {
        val centerLat = 37.7749
        val centerLng = -122.4194
        val radius = 250 // 250 meters

        // Inside zone (very close point)
        val inside = GeoUtils.isInsidePrivacyZone(37.7750, -122.4193, centerLat, centerLng, radius)
        assertTrue(inside)

        // Far away point
        val outside = GeoUtils.isInsidePrivacyZone(37.7850, -122.4093, centerLat, centerLng, radius)
        assertFalse(outside)
    }

    @Test
    fun testTerritoryGridGeneration() {
        val territories = GeoUtils.generateTerritoryGrid(37.7885, -122.3995, gridRadius = 2)
        // (2*2 + 1) * (2*2 + 1) = 5 * 5 = 25 cells
        assertEquals(25, territories.size)

        // All initial territories should start unclaimed (NEUTRAL) with no fake players
        assertTrue(territories.all { it.ownerType == TerritoryOwnerType.NEUTRAL })

        val dynamicSector = GeoUtils.createSectorForLocation(37.7885, -122.3995)
        assertEquals(TerritoryOwnerType.NEUTRAL, dynamicSector.ownerType)
        val pt = GpsLocationPoint(
            latitude = dynamicSector.centerLat,
            longitude = dynamicSector.centerLng
        )
        assertTrue(GeoUtils.isPointInTerritory(pt, dynamicSector))
    }
}
