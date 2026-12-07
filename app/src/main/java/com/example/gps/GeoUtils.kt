package com.example.gps

import com.example.model.GpsLocationPoint
import com.example.model.LatLng
import com.example.model.Territory
import com.example.model.TerritoryOwnerType
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object GeoUtils {
    private const val EARTH_RADIUS_METERS = 6371000.0

    // Grid cell size in degrees (approx 160-180 meters)
    const val GRID_LAT_STEP = 0.0015
    const val GRID_LNG_STEP = 0.0020

    /**
     * Calculates distance in meters between two points using the Haversine formula.
     */
    fun haversineDistanceMeters(
        lat1: Double, lon1: Double,
        lat2: Double, lon2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)

        val a = sin(dLat / 2).pow(2.0) +
                cos(rLat1) * cos(rLat2) * sin(dLon / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))

        return EARTH_RADIUS_METERS * c
    }

    /**
     * Format pace in minutes and seconds per km (e.g., 5'24"/km)
     */
    fun formatPace(paceSecPerKm: Double): String {
        if (paceSecPerKm <= 0.0 || paceSecPerKm.isInfinite() || paceSecPerKm.isNaN() || paceSecPerKm > 3600) {
            return "--'--\""
        }
        val mins = (paceSecPerKm / 60).toInt()
        val secs = (paceSecPerKm % 60).toInt()
        return String.format(Locale.US, "%d'%02d\"", mins, secs)
    }

    /**
     * Format time in HH:MM:SS or MM:SS
     */
    fun formatDuration(durationSeconds: Long): String {
        val hours = durationSeconds / 3600
        val minutes = (durationSeconds % 3600) / 60
        val seconds = durationSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    /**
     * Estimate calories burned for running: roughly 65 kcal per km for average 70kg runner
     */
    fun estimateCalories(distanceKm: Double): Int {
        return (distanceKm * 68.0).roundToInt()
    }

    /**
     * Check if a location point is inside a privacy exclusion zone
     */
    fun isInsidePrivacyZone(
        lat: Double,
        lng: Double,
        privacyLat: Double,
        privacyLng: Double,
        radiusMeters: Int
    ): Boolean {
        return haversineDistanceMeters(lat, lng, privacyLat, privacyLng) <= radiusMeters
    }

    /**
     * Generates a stable grid of territories around a center coordinate.
     */
    fun generateTerritoryGrid(
        centerLat: Double,
        centerLng: Double,
        gridRadius: Int = 3
    ): List<Territory> {
        val list = mutableListOf<Territory>()

        // Align center to step boundaries
        val baseIndexLat = kotlin.math.floor(centerLat / GRID_LAT_STEP).toInt()
        val baseIndexLng = kotlin.math.floor(centerLng / GRID_LNG_STEP).toInt()

        for (dx in -gridRadius..gridRadius) {
            for (dy in -gridRadius..gridRadius) {
                list.add(createSectorFromGridIndices(baseIndexLat + dx, baseIndexLng + dy))
            }
        }
        return list
    }

    /**
     * Dynamically creates the unclaimed sector cell containing the given GPS coordinate.
     */
    fun createSectorForLocation(lat: Double, lng: Double): Territory {
        val idxLat = kotlin.math.floor(lat / GRID_LAT_STEP).toInt()
        val idxLng = kotlin.math.floor(lng / GRID_LNG_STEP).toInt()
        return createSectorFromGridIndices(idxLat, idxLng)
    }

    private fun createSectorFromGridIndices(idxLat: Int, idxLng: Int): Territory {
        val minLat = idxLat * GRID_LAT_STEP
        val maxLat = minLat + GRID_LAT_STEP
        val minLng = idxLng * GRID_LNG_STEP
        val maxLng = minLng + GRID_LNG_STEP
        val cLat = (minLat + maxLat) / 2.0
        val cLng = (minLng + maxLng) / 2.0

        val districtNames = listOf(
            "North Grid", "Central Core", "East Corridor", "Skyline Verge",
            "Metro Plaza", "Harbor District", "Apex Heights", "Park Square",
            "River Park", "Echo Valley", "Main Boulevard", "Zenith Sector",
            "Sun Corridor", "Bay Haven", "Cross Strip", "Horizon Ring"
        )
        val hash = kotlin.math.abs(idxLat * 31 + idxLng * 17)
        val sectorCode = "SEC-${(kotlin.math.abs(idxLat) % 9) + 1}${('A'.code + (kotlin.math.abs(idxLng) % 26)).toChar()}"
        val name = districtNames[hash % districtNames.size]

        return Territory(
            id = "T_${idxLat}_${idxLng}",
            sectorCode = sectorCode,
            name = name,
            centerLat = cLat,
            centerLng = cLng,
            minLat = minLat,
            maxLat = maxLat,
            minLng = minLng,
            maxLng = maxLng,
            ownerType = TerritoryOwnerType.NEUTRAL,
            ownerName = "Unclaimed Zone",
            capturedAt = 0L,
            defenseLevel = 1,
            conquestDistanceRequiredM = 100.0f,
            currentProgressM = 0.0f
        )
    }

    /**
     * Checks if coordinates fall inside the territory bounds
     */
    fun isPointInTerritory(point: GpsLocationPoint, territory: Territory): Boolean {
        return point.latitude in territory.minLat..territory.maxLat &&
                point.longitude in territory.minLng..territory.maxLng
    }
}
