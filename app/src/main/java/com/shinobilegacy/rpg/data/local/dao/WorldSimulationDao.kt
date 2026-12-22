package com.shinobilegacy.rpg.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.shinobilegacy.rpg.data.local.entity.CharacterOrganizationEntity
import com.shinobilegacy.rpg.data.local.entity.VillageStateEntity
import com.shinobilegacy.rpg.data.local.entity.WorldEventRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorldSimulationDao {
    @Query("SELECT * FROM village_states WHERE worldStateId = :worldStateId ORDER BY villageName ASC")
    fun observeVillages(worldStateId: String): Flow<List<VillageStateEntity>>

    @Query("SELECT * FROM village_states WHERE worldStateId = :worldStateId")
    suspend fun getVillages(worldStateId: String): List<VillageStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVillages(villages: List<VillageStateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVillage(village: VillageStateEntity)

    @Query("SELECT * FROM world_event_records WHERE worldStateId = :worldStateId ORDER BY recordedAtEpochMs DESC")
    fun observeEvents(worldStateId: String): Flow<List<WorldEventRecordEntity>>

    @Query("SELECT templateId FROM world_event_records WHERE worldStateId = :worldStateId ORDER BY recordedAtEpochMs DESC LIMIT 4")
    suspend fun getRecentEventTemplateIds(worldStateId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: WorldEventRecordEntity)

    @Query("SELECT * FROM character_organizations WHERE characterId = :characterId ORDER BY joinedAtEpochMs DESC")
    fun observeOrganizations(characterId: String): Flow<List<CharacterOrganizationEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM character_organizations WHERE characterId = :characterId AND organizationId = :organizationId)")
    suspend fun isMember(characterId: String, organizationId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun joinOrganization(entry: CharacterOrganizationEntity)

    @Query("DELETE FROM character_organizations WHERE characterId = :characterId AND organizationId = :organizationId")
    suspend fun leaveOrganization(characterId: String, organizationId: String)
}
