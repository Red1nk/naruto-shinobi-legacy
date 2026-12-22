package com.shinobilegacy.rpg.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.shinobilegacy.rpg.data.local.entity.NpcMemoryEntity
import com.shinobilegacy.rpg.data.local.entity.NpcStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NpcDao {
    @Query("SELECT * FROM npc_states WHERE worldStateId = :worldStateId ORDER BY friendship DESC, respect DESC")
    fun observeStatesForWorld(worldStateId: String): Flow<List<NpcStateEntity>>

    @Query("SELECT * FROM npc_states WHERE worldStateId = :worldStateId")
    suspend fun getStatesForWorld(worldStateId: String): List<NpcStateEntity>

    @Query("SELECT * FROM npc_states WHERE worldStateId = :worldStateId AND npcId = :npcId LIMIT 1")
    suspend fun getState(worldStateId: String, npcId: String): NpcStateEntity?

    @Query("SELECT * FROM npc_states WHERE worldStateId = :worldStateId AND npcId = :npcId LIMIT 1")
    fun observeState(worldStateId: String, npcId: String): Flow<NpcStateEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertState(state: NpcStateEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStates(states: List<NpcStateEntity>)

    @Query("SELECT * FROM npc_memories WHERE worldStateId = :worldStateId AND npcId = :npcId ORDER BY recordedAtEpochMs DESC")
    fun observeMemories(worldStateId: String, npcId: String): Flow<List<NpcMemoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: NpcMemoryEntity)
}
