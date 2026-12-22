package com.shinobilegacy.rpg.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CharacterProgressionDao {
    @Query("SELECT * FROM character_progression WHERE characterId = :characterId LIMIT 1")
    suspend fun getByCharacterId(characterId: String): CharacterProgressionEntity?

    @Query("SELECT * FROM character_progression WHERE characterId = :characterId LIMIT 1")
    fun observeByCharacterId(characterId: String): Flow<CharacterProgressionEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progression: CharacterProgressionEntity)

    @Update
    suspend fun update(progression: CharacterProgressionEntity)
}
