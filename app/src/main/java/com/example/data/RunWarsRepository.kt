package com.example.data

import android.content.Context
import com.example.gps.GeoUtils
import com.example.model.GpsLocationPoint
import com.example.model.LeaderboardUser
import com.example.model.RunRecord
import com.example.model.Territory
import com.example.model.TerritoryOwnerType
import com.example.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Multiplayer architecture contract for authoritative cloud synchronization.
 * Currently runs in single-device Demo Mode with local persistence.
 */
interface MultiplayerSyncService {
    val isDemoMode: Boolean get() = true
    val serverStatusMessage: String get() = "Single-Device Demo Mode (Ready for Firebase/Cloud sync)"
    suspend fun syncTerritories(localTerritories: List<Territory>): List<Territory>
}

class DefaultMultiplayerSyncService : MultiplayerSyncService {
    override suspend fun syncTerritories(localTerritories: List<Territory>): List<Territory> {
        // In local mode, returns authoritative local state
        return localTerritories
    }
}

class RunWarsRepository(context: Context) {
    private val database = AppDatabase.getInstance(context)
    private val runDao = database.runDao()
    private val territoryDao = database.territoryDao()
    private val userProfileDao = database.userProfileDao()

    val syncService: MultiplayerSyncService = DefaultMultiplayerSyncService()

    val runsFlow: Flow<List<RunRecord>> = runDao.getAllRuns()
        .map { list -> list.map { it.toModel() } }
        .flowOn(Dispatchers.IO)

    val territoriesFlow: Flow<List<Territory>> = territoryDao.getAllTerritories()
        .map { list -> list.map { it.toModel() } }
        .flowOn(Dispatchers.IO)

    val userProfileFlow: Flow<UserProfile> = userProfileDao.getUserProfile()
        .map { it?.toModel() ?: UserProfile() }
        .flowOn(Dispatchers.IO)

    suspend fun initializeTerritoriesIfNeeded(centerLat: Double, centerLng: Double) = withContext(Dispatchers.IO) {
        val existing = territoryDao.getTerritoriesSnapshot()
        if (existing.isEmpty()) {
            val generated = GeoUtils.generateTerritoryGrid(centerLat, centerLng, gridRadius = 3)
            territoryDao.insertAll(generated.map { it.toEntity() })
        }
    }

    suspend fun ensureTerritoryExists(territory: Territory) = withContext(Dispatchers.IO) {
        territoryDao.insertIfAbsent(territory.toEntity())
    }

    suspend fun saveRun(run: RunRecord) = withContext(Dispatchers.IO) {
        runDao.insertRun(run.toEntity())

        // Update profile stats
        val existingProfile = userProfileDao.getProfileSnapshot()?.toModel() ?: UserProfile()

        val additionalKm = run.distanceMeters / 1000.0
        val newTotalKm = existingProfile.totalDistanceKm + additionalKm
        val newWeeklyKm = existingProfile.weeklyDistanceKm + additionalKm
        val newMonthlyKm = existingProfile.monthlyDistanceKm + additionalKm
        val newTotalRuns = existingProfile.totalRuns + 1
        val earnedXp = (additionalKm * 100).toInt() + (run.capturedCount * 250)
        var newXp = existingProfile.currentXp + earnedXp
        var newLevel = existingProfile.level
        var nextLevelXp = existingProfile.xpForNextLevel

        while (newXp >= nextLevelXp) {
            newXp -= nextLevelXp
            newLevel++
            nextLevelXp = (nextLevelXp * 1.3).toInt()
        }

        val updatedProfile = existingProfile.copy(
            totalRuns = newTotalRuns,
            totalDistanceKm = (newTotalKm * 10).toInt() / 10.0,
            weeklyDistanceKm = (newWeeklyKm * 10).toInt() / 10.0,
            monthlyDistanceKm = (newMonthlyKm * 10).toInt() / 10.0,
            currentXp = newXp,
            level = newLevel,
            xpForNextLevel = nextLevelXp
        )
        userProfileDao.insertOrUpdateProfile(updatedProfile.toEntity())
    }

    suspend fun captureTerritory(territory: Territory, playerName: String) = withContext(Dispatchers.IO) {
        territoryDao.insertIfAbsent(territory.toEntity())
        territoryDao.updateOwnership(
            id = territory.id,
            ownerType = TerritoryOwnerType.PLAYER.name,
            ownerName = playerName,
            timestamp = System.currentTimeMillis(),
            defense = (territory.defenseLevel + 1).coerceAtMost(5)
        )
    }

    suspend fun updateTerritoryProgress(territory: Territory, additionalMeters: Float): Boolean = withContext(Dispatchers.IO) {
        val newProgress = territory.currentProgressM + additionalMeters
        if (newProgress >= territory.conquestDistanceRequiredM) {
            captureTerritory(territory, "RUNNER_01")
            true
        } else {
            territoryDao.updateTerritory(territory.copy(currentProgressM = newProgress).toEntity())
            false
        }
    }

    suspend fun updateProfile(profile: UserProfile) = withContext(Dispatchers.IO) {
        userProfileDao.insertOrUpdateProfile(profile.toEntity())
    }

    /**
     * Returns real active participants only (no fake/seeded users).
     */
    fun getLeaderboardEntries(
        currentUserProfile: UserProfile,
        liveTerritoriesCount: Int = currentUserProfile.territoriesOwned
    ): List<LeaderboardUser> {
        if (currentUserProfile.totalRuns == 0 && liveTerritoriesCount == 0 && currentUserProfile.totalDistanceKm <= 0.0) {
            return emptyList()
        }
        return listOf(
            LeaderboardUser(
                rank = 1,
                callsign = currentUserProfile.callsign,
                level = currentUserProfile.level,
                territoriesCount = liveTerritoriesCount,
                weeklyKm = currentUserProfile.weeklyDistanceKm,
                monthlyKm = currentUserProfile.monthlyDistanceKm,
                faction = "Player",
                isCurrentUser = true
            )
        )
    }

    // Converters
    private fun RunEntity.toModel(): RunRecord {
        val points = pointsEncoded.split(";").mapNotNull { token ->
            if (token.isBlank()) null else {
                val parts = token.split(",")
                if (parts.size >= 2) {
                    GpsLocationPoint(
                        latitude = parts[0].toDoubleOrNull() ?: 0.0,
                        longitude = parts[1].toDoubleOrNull() ?: 0.0,
                        speed = parts.getOrNull(2)?.toFloatOrNull() ?: 0.0f
                    )
                } else null
            }
        }
        return RunRecord(
            id = id,
            startTime = startTime,
            endTime = endTime,
            distanceMeters = distanceMeters,
            durationSeconds = durationSeconds,
            avgPaceSecPerKm = avgPaceSecPerKm,
            calories = calories,
            capturedCount = capturedCount,
            stolenCount = stolenCount,
            routePoints = points
        )
    }

    private fun RunRecord.toEntity(): RunEntity {
        val encoded = routePoints.joinToString(";") {
            "${it.latitude},${it.longitude},${it.speed}"
        }
        return RunEntity(
            id = id,
            startTime = startTime,
            endTime = endTime,
            distanceMeters = distanceMeters,
            durationSeconds = durationSeconds,
            avgPaceSecPerKm = avgPaceSecPerKm,
            calories = calories,
            capturedCount = capturedCount,
            stolenCount = stolenCount,
            pointsEncoded = encoded
        )
    }

    private fun TerritoryEntity.toModel(): Territory {
        val type = try {
            TerritoryOwnerType.valueOf(ownerType)
        } catch (e: Exception) {
            TerritoryOwnerType.NEUTRAL
        }
        return Territory(
            id = id,
            sectorCode = sectorCode,
            name = name,
            centerLat = centerLat,
            centerLng = centerLng,
            minLat = minLat,
            maxLat = maxLat,
            minLng = minLng,
            maxLng = maxLng,
            ownerType = type,
            ownerName = ownerName,
            capturedAt = capturedAt,
            defenseLevel = defenseLevel,
            conquestDistanceRequiredM = conquestDistanceRequiredM,
            currentProgressM = currentProgressM
        )
    }

    private fun Territory.toEntity(): TerritoryEntity {
        return TerritoryEntity(
            id = id,
            sectorCode = sectorCode,
            name = name,
            centerLat = centerLat,
            centerLng = centerLng,
            minLat = minLat,
            maxLat = maxLat,
            minLng = minLng,
            maxLng = maxLng,
            ownerType = ownerType.name,
            ownerName = ownerName,
            capturedAt = capturedAt,
            defenseLevel = defenseLevel,
            conquestDistanceRequiredM = conquestDistanceRequiredM,
            currentProgressM = currentProgressM
        )
    }

    private fun UserProfileEntity.toModel(): UserProfile {
        return UserProfile(
            callsign = callsign,
            title = title,
            level = level,
            currentXp = currentXp,
            xpForNextLevel = xpForNextLevel,
            totalRuns = totalRuns,
            totalDistanceKm = totalDistanceKm,
            territoriesOwned = territoriesOwned,
            weeklyDistanceKm = weeklyDistanceKm,
            monthlyDistanceKm = monthlyDistanceKm,
            privacyZoneEnabled = privacyZoneEnabled,
            privacyRadiusMeters = privacyRadiusMeters,
            privacyCenterLat = privacyCenterLat,
            privacyCenterLng = privacyCenterLng
        )
    }

    private fun UserProfile.toEntity(): UserProfileEntity {
        return UserProfileEntity(
            id = "local_player",
            callsign = callsign,
            title = title,
            level = level,
            currentXp = currentXp,
            xpForNextLevel = xpForNextLevel,
            totalRuns = totalRuns,
            totalDistanceKm = totalDistanceKm,
            territoriesOwned = territoriesOwned,
            weeklyDistanceKm = weeklyDistanceKm,
            monthlyDistanceKm = monthlyDistanceKm,
            privacyZoneEnabled = privacyZoneEnabled,
            privacyRadiusMeters = privacyRadiusMeters,
            privacyCenterLat = privacyCenterLat,
            privacyCenterLng = privacyCenterLng
        )
    }
}
