package com.shinobilegacy.rpg.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.shinobilegacy.rpg.data.local.entity.KnownJutsuEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface KnownJutsuDao {
    @Query("SELECT * FROM known_jutsu WHERE characterId = :characterId ORDER BY learnedAtEpochMs ASC")
    fun observeForCharacter(characterId: String): Flow<List<KnownJutsuEntity>>

    @Query("SELECT * FROM known_jutsu WHERE characterId = :characterId")
    suspend fun getForCharacter(characterId: String): List<KnownJutsuEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM known_jutsu WHERE characterId = :characterId AND jutsuId = :jutsuId)")
    suspend fun isKnown(characterId: String, jutsuId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: KnownJutsuEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entries: List<KnownJutsuEntity>)
}
