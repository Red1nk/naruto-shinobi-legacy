package com.shinobilegacy.rpg.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.shinobilegacy.rpg.data.local.entity.MissionRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MissionRecordDao {
    @Query("SELECT * FROM mission_records WHERE characterId = :characterId ORDER BY recordedAtEpochMs DESC")
    fun observeForCharacter(characterId: String): Flow<List<MissionRecordEntity>>

    @Query("SELECT * FROM mission_records WHERE characterId = :characterId ORDER BY recordedAtEpochMs DESC")
    suspend fun getForCharacter(characterId: String): List<MissionRecordEntity>

    @Query("SELECT missionId FROM mission_records WHERE characterId = :characterId AND status = 'COMPLETED'")
    suspend fun getCompletedMissionIds(characterId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: MissionRecordEntity)
}
