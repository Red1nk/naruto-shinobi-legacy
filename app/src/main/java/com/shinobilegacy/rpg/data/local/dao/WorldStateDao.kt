package com.shinobilegacy.rpg.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.shinobilegacy.rpg.data.local.entity.WorldStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorldStateDao {
    @Query("SELECT * FROM world_states WHERE worldStateId = :worldStateId LIMIT 1")
    suspend fun getById(worldStateId: String): WorldStateEntity?

    @Query("SELECT * FROM world_states WHERE worldStateId = :worldStateId LIMIT 1")
    fun observeById(worldStateId: String): Flow<WorldStateEntity?>

    @Query("SELECT * FROM world_states ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<WorldStateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(worldState: WorldStateEntity)

    @Update
    suspend fun update(worldState: WorldStateEntity)

    @Query("DELETE FROM world_states WHERE worldStateId = :worldStateId")
    suspend fun deleteById(worldStateId: String)
}
