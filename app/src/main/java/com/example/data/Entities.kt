package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.TerritoryOwnerType

@Entity(tableName = "runs")
data class RunEntity(
    @PrimaryKey val id: String,
    val startTime: Long,
    val endTime: Long,
    val distanceMeters: Double,
    val durationSeconds: Long,
    val avgPaceSecPerKm: Double,
    val calories: Int,
    val capturedCount: Int,
    val stolenCount: Int,
    val pointsEncoded: String // "lat,lng,speed;lat,lng,speed;..."
)

@Entity(tableName = "territories")
data class TerritoryEntity(
    @PrimaryKey val id: String,
    val sectorCode: String,
    val name: String,
    val centerLat: Double,
    val centerLng: Double,
    val minLat: Double,
    val maxLat: Double,
    val minLng: Double,
    val maxLng: Double,
    val ownerType: String,
    val ownerName: String,
    val capturedAt: Long,
    val defenseLevel: Int,
    val conquestDistanceRequiredM: Float,
    val currentProgressM: Float
)

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: String = "local_player",
    val callsign: String,
    val title: String,
    val level: Int,
    val currentXp: Int,
    val xpForNextLevel: Int,
    val totalRuns: Int,
    val totalDistanceKm: Double,
    val territoriesOwned: Int,
    val weeklyDistanceKm: Double,
    val monthlyDistanceKm: Double,
    val privacyZoneEnabled: Boolean,
    val privacyRadiusMeters: Int,
    val privacyCenterLat: Double,
    val privacyCenterLng: Double
)
