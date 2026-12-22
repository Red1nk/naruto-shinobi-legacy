package com.shinobilegacy.rpg.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.shinobilegacy.rpg.data.local.entity.DiscoveredLocationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DiscoveredLocationDao {
    @Query("SELECT * FROM discovered_locations WHERE worldStateId = :worldStateId ORDER BY discoveredAtEpochMs ASC")
    fun observeForWorld(worldStateId: String): Flow<List<DiscoveredLocationEntity>>

    @Query("SELECT locationId FROM discovered_locations WHERE worldStateId = :worldStateId")
    suspend fun getIdsForWorld(worldStateId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: DiscoveredLocationEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entries: List<DiscoveredLocationEntity>)
}
