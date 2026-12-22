package com.shinobilegacy.rpg.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.shinobilegacy.rpg.data.local.entity.DeathRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DeathRecordDao {
    @Query("SELECT * FROM death_records ORDER BY recordedAtEpochMs DESC")
    fun observeAll(): Flow<List<DeathRecordEntity>>

    @Query("SELECT * FROM death_records WHERE characterId = :characterId LIMIT 1")
    suspend fun getByCharacterId(characterId: String): DeathRecordEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM death_records WHERE characterId = :characterId)")
    suspend fun isCharacterPermanentlyDead(characterId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(record: DeathRecordEntity)
}
