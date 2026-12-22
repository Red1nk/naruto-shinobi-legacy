package com.shinobilegacy.rpg.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.shinobilegacy.rpg.data.local.entity.SaveSlotEntity
import com.shinobilegacy.rpg.domain.model.SaveSlotStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface SaveSlotDao {
    @Query("SELECT * FROM save_slots ORDER BY lastSavedAtEpochMs DESC")
    fun observeAllSlots(): Flow<List<SaveSlotEntity>>

    @Query("SELECT * FROM save_slots WHERE status = 'ACTIVE' ORDER BY lastSavedAtEpochMs DESC LIMIT 1")
    fun observeMostRecentActiveSlot(): Flow<SaveSlotEntity?>

    @Query("SELECT * FROM save_slots WHERE slotId = :slotId LIMIT 1")
    suspend fun getById(slotId: String): SaveSlotEntity?

    @Query("SELECT * FROM save_slots WHERE slotId = :slotId LIMIT 1")
    fun observeById(slotId: String): Flow<SaveSlotEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(slot: SaveSlotEntity)

    @Update
    suspend fun update(slot: SaveSlotEntity)

    @Query("UPDATE save_slots SET lastSavedAtEpochMs = :timestampMs WHERE slotId = :slotId")
    suspend fun touchLastSaved(slotId: String, timestampMs: Long)

    @Query("UPDATE save_slots SET status = :status, deathSealed = :deathSealed, lastSavedAtEpochMs = :timestampMs WHERE slotId = :slotId")
    suspend fun updateStatus(slotId: String, status: SaveSlotStatus, deathSealed: Boolean, timestampMs: Long)

    @Query("DELETE FROM save_slots WHERE slotId = :slotId")
    suspend fun deleteById(slotId: String)
}
