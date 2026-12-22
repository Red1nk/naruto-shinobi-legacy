package com.shinobilegacy.rpg.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shinobilegacy.rpg.domain.model.NinjaRank

@Entity(
    tableName = "death_records",
    indices = [
        Index(value = ["characterId"], unique = true),
        Index(value = ["worldStateId"])
    ]
)
data class DeathRecordEntity(
    @PrimaryKey val recordId: String,
    val worldStateId: String,
    val characterId: String,
    val fullName: String,
    val ageAtDeath: Int,
    val clanName: String,
    val villageName: String,
    val rankAtDeath: NinjaRank,
    val causeOfDeath: String,
    val accomplishmentsSummary: String,
    val legacyNote: String,
    val inGameDateOfDeath: String,
    val recordedAtEpochMs: Long
)
