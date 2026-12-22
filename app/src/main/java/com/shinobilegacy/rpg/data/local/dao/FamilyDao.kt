package com.shinobilegacy.rpg.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.shinobilegacy.rpg.data.local.entity.FamilyMemberEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FamilyDao {
    @Query("SELECT * FROM family_members WHERE worldStateId = :worldStateId ORDER BY createdAtEpochMs DESC")
    fun observeForWorld(worldStateId: String): Flow<List<FamilyMemberEntity>>

    @Query("SELECT * FROM family_members WHERE parentCharacterId = :characterId ORDER BY createdAtEpochMs ASC")
    suspend fun getForCharacter(characterId: String): List<FamilyMemberEntity>

    @Query("SELECT * FROM family_members WHERE worldStateId = :worldStateId")
    suspend fun getForWorld(worldStateId: String): List<FamilyMemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(member: FamilyMemberEntity)
}
