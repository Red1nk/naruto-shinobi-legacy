package com.shinobilegacy.rpg.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.shinobilegacy.rpg.data.local.entity.JournalEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries WHERE characterId = :characterId ORDER BY createdAtEpochMs DESC")
    fun observeForCharacter(characterId: String): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE characterId = :characterId ORDER BY createdAtEpochMs DESC")
    suspend fun getForCharacter(characterId: String): List<JournalEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: JournalEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<JournalEntryEntity>)
}
