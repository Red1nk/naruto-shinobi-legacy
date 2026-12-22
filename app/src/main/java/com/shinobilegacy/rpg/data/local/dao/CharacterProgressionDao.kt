package com.shinobilegacy.rpg.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CharacterProgressionDao {
    @Query("SELECT * FROM character_progression WHERE characterId = :characterId LIMIT 1")
    suspend fun getByCharacterId(characterId: String): CharacterProgressionEntity?

    @Query("SELECT * FROM character_progression WHERE characterId = :characterId LIMIT 1")
    fun observeByCharacterId(characterId: String): Flow<CharacterProgressionEntity?>

    @Upsert
    suspend fun upsert(progression: CharacterProgressionEntity)

    @Update
    suspend fun update(progression: CharacterProgressionEntity)
}
