package com.example.model

data class LatLng(
    val latitude: Double,
    val longitude: Double
)

data class GpsLocationPoint(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double = 0.0,
    val accuracy: Float = 5.0f,
    val speed: Float = 0.0f, // m/s
    val timestamp: Long = System.currentTimeMillis()
)

enum class TerritoryOwnerType {
    PLAYER,
    RIVAL_ALPHA,  // Vortex (Neon Red)
    RIVAL_BETA,   // Solaris (Neon Orange)
    NEUTRAL
}

data class Territory(
    val id: String,
    val sectorCode: String,
    val name: String,
    val centerLat: Double,
    val centerLng: Double,
    val minLat: Double,
    val maxLat: Double,
    val minLng: Double,
    val maxLng: Double,
    val ownerType: TerritoryOwnerType,
    val ownerName: String,
    val capturedAt: Long,
    val defenseLevel: Int = 1, // 1 to 5
    val conquestDistanceRequiredM: Float = 120.0f, // Meters needed within sector to capture
    val currentProgressM: Float = 0.0f
) {
    val isOwnedByPlayer: Boolean get() = ownerType == TerritoryOwnerType.PLAYER
}

data class RunRecord(
    val id: String,
    val startTime: Long,
    val endTime: Long,
    val distanceMeters: Double,
    val durationSeconds: Long,
    val avgPaceSecPerKm: Double,
    val calories: Int,
    val capturedCount: Int,
    val stolenCount: Int,
    val routePoints: List<GpsLocationPoint>
)

data class UserProfile(
    val callsign: String = "RUNNER_01",
    val title: String = "Rookie Runner",
    val level: Int = 1,
    val currentXp: Int = 0,
    val xpForNextLevel: Int = 500,
    val totalRuns: Int = 0,
    val totalDistanceKm: Double = 0.0,
    val territoriesOwned: Int = 0,
    val weeklyDistanceKm: Double = 0.0,
    val monthlyDistanceKm: Double = 0.0,
    val privacyZoneEnabled: Boolean = false,
    val privacyRadiusMeters: Int = 250,
    val privacyCenterLat: Double = 37.7749,
    val privacyCenterLng: Double = -122.4194
)

data class LeaderboardUser(
    val rank: Int,
    val callsign: String,
    val level: Int,
    val territoriesCount: Int,
    val weeklyKm: Double,
    val monthlyKm: Double,
    val faction: String,
    val isCurrentUser: Boolean = false
)

enum class GpsSignalQuality {
    SEARCHING,
    WEAK,
    GOOD,
    EXCELLENT
}

enum class RunState {
    IDLE,
    RUNNING,
    PAUSED,
    FINISHED
}

data class ActiveSectorProgress(
    val territory: Territory,
    val progressMeters: Float,
    val targetMeters: Float
) {
    val ratio: Float get() = if (targetMeters > 0f) (progressMeters / targetMeters).coerceIn(0f, 1f) else 0f
}

