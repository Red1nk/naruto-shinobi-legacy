package com.shinobilegacy.rpg.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.shinobilegacy.rpg.data.local.entity.CharacterEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CharacterDao {
    @Query("SELECT * FROM characters WHERE characterId = :characterId LIMIT 1")
    suspend fun getById(characterId: String): CharacterEntity?

    @Query("SELECT * FROM characters WHERE characterId = :characterId LIMIT 1")
    fun observeById(characterId: String): Flow<CharacterEntity?>

    @Query("SELECT * FROM characters")
    fun observeAll(): Flow<List<CharacterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(character: CharacterEntity)

    @Update
    suspend fun update(character: CharacterEntity)

    @Query("UPDATE characters SET isAlive = 0, currentHealth = 0, currentActivity = :finalNote WHERE characterId = :characterId")
    suspend fun markDeceased(characterId: String, finalNote: String)
}
