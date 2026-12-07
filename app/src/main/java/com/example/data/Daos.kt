package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RunDao {
    @Query("SELECT * FROM runs ORDER BY startTime DESC")
    fun getAllRuns(): Flow<List<RunEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRun(run: RunEntity)

    @Query("DELETE FROM runs")
    suspend fun deleteAllRuns()
}

@Dao
interface TerritoryDao {
    @Query("SELECT * FROM territories")
    fun getAllTerritories(): Flow<List<TerritoryEntity>>

    @Query("SELECT * FROM territories")
    suspend fun getTerritoriesSnapshot(): List<TerritoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(territories: List<TerritoryEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(territory: TerritoryEntity)

    @Update
    suspend fun updateTerritory(territory: TerritoryEntity)

    @Query("UPDATE territories SET ownerType = :ownerType, ownerName = :ownerName, capturedAt = :timestamp, defenseLevel = :defense WHERE id = :id")
    suspend fun updateOwnership(id: String, ownerType: String, ownerName: String, timestamp: Long, defense: Int)
}

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 'local_player' LIMIT 1")
    fun getUserProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 'local_player' LIMIT 1")
    suspend fun getProfileSnapshot(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProfile(profile: UserProfileEntity)
}
